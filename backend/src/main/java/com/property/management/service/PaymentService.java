package com.property.management.service;

import com.property.management.dto.*;
import com.property.management.entity.*;
import com.property.management.lock.DistributedLock;
import com.property.management.lock.LockAcquisitionException;
import com.property.management.repository.*;
import com.property.management.websocket.WebSocketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PaymentService {

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private BillDetailRepository billDetailRepository;

    @Autowired
    private PaymentRecordRepository paymentRecordRepository;

    @Autowired
    private OwnerRepository ownerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FeeTypeRepository feeTypeRepository;

    @Autowired
    private DistributedLock distributedLock;

    @Autowired
    private WebSocketService webSocketService;

    private static final String BILL_LOCK_PREFIX = "payment:bill:";
    private static final String CREATE_BILL_LOCK_PREFIX = "payment:create:";
    private static final long LOCK_WAIT_TIME = 5;
    private static final long LOCK_LEASE_TIME = 30;
    private static final TimeUnit LOCK_TIME_UNIT = TimeUnit.SECONDS;

    public List<BillResponse> getMyBills(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        List<Bill> bills = billRepository.findByOwnerOrderByCreatedAtDesc(owner);
        return bills.stream().map(this::convertToBillResponse).collect(Collectors.toList());
    }

    public List<BillResponse> getMyPendingBills(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        List<Bill> bills = billRepository.findByOwnerAndStatus(owner, Bill.Status.PENDING);
        return bills.stream().map(this::convertToBillResponse).collect(Collectors.toList());
    }

    public BillResponse getBillDetail(Long billId) {
        Bill bill = billRepository.findById(billId)
            .orElseThrow(() -> new RuntimeException("账单不存在"));
        return convertToBillResponse(bill);
    }

    public List<PaymentRecordResponse> getMyPaymentHistory(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        List<PaymentRecord> records = paymentRecordRepository.findByOwnerOrderByPaidAtDesc(owner);
        return records.stream().map(this::convertToPaymentRecordResponse).collect(Collectors.toList());
    }

    @Transactional(isolation = Isolation.SERIALIZABLE, rollbackFor = Exception.class)
    public PaymentRecordResponse payBill(String username, PaymentRequest request) {
        String lockKey = BILL_LOCK_PREFIX + request.getBillId();
        
        try {
            return distributedLock.executeWithLock(
                lockKey,
                LOCK_WAIT_TIME,
                LOCK_LEASE_TIME,
                LOCK_TIME_UNIT,
                () -> doPayBill(username, request),
                "支付处理中，请稍后重试"
            );
        } catch (LockAcquisitionException e) {
            log.error("获取支付分布式锁失败，lockKey: {}", lockKey, e);
            throw e;
        }
    }

    private PaymentRecordResponse doPayBill(String username, PaymentRequest request) {
        log.info("开始支付账单，billId: {}, username: {}", request.getBillId(), username);

        validatePaymentRequest(request);

        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        Bill bill = billRepository.findById(request.getBillId())
            .orElseThrow(() -> new RuntimeException("账单不存在"));

        if (!bill.getOwner().getId().equals(owner.getId())) {
            throw new RuntimeException("无权支付此账单");
        }

        if (bill.getStatus() == Bill.Status.PAID) {
            throw new RuntimeException("账单已支付，请勿重复操作");
        }

        if (bill.getStatus() == Bill.Status.OVERDUE) {
            log.warn("账单已逾期，billId: {}", bill.getId());
        }

        validateAmount(bill.getAmount());

        PaymentRecord paymentRecord = new PaymentRecord();
        paymentRecord.setOwner(owner);
        paymentRecord.setBill(bill);
        paymentRecord.setAmount(bill.getAmount());
        paymentRecord.setPaymentMethod(request.getPaymentMethod());
        paymentRecord.setTransactionId(request.getTransactionId() != null && !request.getTransactionId().isEmpty() ? 
            request.getTransactionId() : generateTransactionId());
        paymentRecord.setPaidAt(LocalDateTime.now());

        paymentRecord = paymentRecordRepository.save(paymentRecord);

        bill.setStatus(Bill.Status.PAID);
        bill.setPaidAt(LocalDateTime.now());
        billRepository.save(bill);

        log.info("账单支付成功，billId: {}, paymentRecordId: {}", bill.getId(), paymentRecord.getId());

        PaymentRecordResponse response = convertToPaymentRecordResponse(paymentRecord);

        try {
            webSocketService.notifyPaymentCompleted(owner.getUser().getId(), response);
        } catch (Exception e) {
            log.error("WebSocket支付通知推送失败", e);
        }

        return response;
    }

    private void validatePaymentRequest(PaymentRequest request) {
        if (request.getBillId() == null) {
            throw new RuntimeException("账单ID不能为空");
        }
        if (request.getPaymentMethod() == null) {
            throw new RuntimeException("支付方式不能为空");
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new RuntimeException("金额不能为空");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("金额必须大于0，当前金额: " + amount);
        }
        if (amount.scale() > 2) {
            throw new RuntimeException("金额精度不能超过2位小数");
        }
    }

    private String generateTransactionId() {
        return "TXN" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public BillResponse createBill(CreateBillRequest request) {
        String lockKey = CREATE_BILL_LOCK_PREFIX + request.getRoomNumber() + ":" + 
            request.getFeeTypeId() + ":" + request.getBillingPeriod();
        
        try {
            return distributedLock.executeWithLock(
                lockKey,
                LOCK_WAIT_TIME,
                LOCK_LEASE_TIME,
                LOCK_TIME_UNIT,
                () -> doCreateBill(request),
                "账单创建处理中，请稍后重试"
            );
        } catch (LockAcquisitionException e) {
            log.error("获取创建账单分布式锁失败，lockKey: {}", lockKey, e);
            throw e;
        }
    }

    private BillResponse doCreateBill(CreateBillRequest request) {
        log.info("开始创建账单，roomNumber: {}, feeTypeId: {}, billingPeriod: {}", 
            request.getRoomNumber(), request.getFeeTypeId(), request.getBillingPeriod());

        validateCreateBillRequest(request);

        Owner owner = ownerRepository.findByRoomNumber(request.getRoomNumber())
            .orElseThrow(() -> new RuntimeException("业主不存在，roomNumber: " + request.getRoomNumber()));

        FeeType feeType = feeTypeRepository.findById(request.getFeeTypeId())
            .orElseThrow(() -> new RuntimeException("费用类型不存在"));

        validateAmount(request.getAmount());

        if (request.getDetails() != null && !request.getDetails().isEmpty()) {
            BigDecimal totalDetailAmount = request.getDetails().stream()
                .map(d -> {
                    if (d.getAmount() == null) {
                        if (d.getUnitPrice() != null && d.getQuantity() != null) {
                            return d.getUnitPrice().multiply(d.getQuantity());
                        }
                        return BigDecimal.ZERO;
                    }
                    return d.getAmount();
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            if (totalDetailAmount.compareTo(request.getAmount()) != 0) {
                log.warn("账单明细金额之和与账单金额不一致，明细合计: {}, 账单金额: {}", 
                    totalDetailAmount, request.getAmount());
            }
        }

        Bill bill = new Bill();
        bill.setOwner(owner);
        bill.setFeeType(feeType);
        bill.setBillingPeriod(request.getBillingPeriod());
        bill.setAmount(request.getAmount());
        bill.setStatus(Bill.Status.PENDING);
        
        if (request.getDueDate() != null && !request.getDueDate().isEmpty()) {
            try {
                bill.setDueDate(LocalDate.parse(request.getDueDate(), DateTimeFormatter.ISO_LOCAL_DATE));
            } catch (Exception e) {
                throw new RuntimeException("到期日期格式错误，应为yyyy-MM-dd");
            }
        }

        Bill savedBill = billRepository.save(bill);

        if (request.getDetails() != null && !request.getDetails().isEmpty()) {
            for (CreateBillRequest.BillDetailRequest detailReq : request.getDetails()) {
                validateBillDetail(detailReq);
                
                BillDetail detail = new BillDetail();
                detail.setBill(savedBill);
                detail.setItemName(detailReq.getItemName());
                detail.setUnitPrice(detailReq.getUnitPrice());
                detail.setQuantity(detailReq.getQuantity());
                detail.setAmount(detailReq.getAmount() != null ? detailReq.getAmount() : 
                    (detailReq.getUnitPrice() != null && detailReq.getQuantity() != null ? 
                        detailReq.getUnitPrice().multiply(detailReq.getQuantity()) : BigDecimal.ZERO));
                billDetailRepository.save(detail);
            }
        }

        log.info("账单创建成功，billId: {}", savedBill.getId());

        return convertToBillResponse(savedBill);
    }

    private void validateCreateBillRequest(CreateBillRequest request) {
        if (request.getRoomNumber() == null || request.getRoomNumber().trim().isEmpty()) {
            throw new RuntimeException("房间号不能为空");
        }
        if (request.getFeeTypeId() == null) {
            throw new RuntimeException("费用类型不能为空");
        }
        if (request.getBillingPeriod() == null || request.getBillingPeriod().trim().isEmpty()) {
            throw new RuntimeException("账单周期不能为空");
        }
        if (request.getAmount() == null) {
            throw new RuntimeException("金额不能为空");
        }
    }

    private void validateBillDetail(CreateBillRequest.BillDetailRequest detail) {
        if (detail.getItemName() == null || detail.getItemName().trim().isEmpty()) {
            throw new RuntimeException("明细项目名称不能为空");
        }
        if (detail.getUnitPrice() != null && detail.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("明细单价不能为负数");
        }
        if (detail.getQuantity() != null && detail.getQuantity().compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("明细数量不能为负数");
        }
        if (detail.getAmount() != null && detail.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("明细金额不能为负数");
        }
    }

    public List<BillResponse> getAllBills() {
        List<Bill> bills = billRepository.findAll();
        return bills.stream().map(this::convertToBillResponse).collect(Collectors.toList());
    }

    public List<FeeType> getAllFeeTypes() {
        return feeTypeRepository.findAll();
    }

    private BillResponse convertToBillResponse(Bill bill) {
        BillResponse response = new BillResponse();
        response.setId(bill.getId());
        response.setFeeTypeName(bill.getFeeType().getName());
        response.setFeeTypeCode(bill.getFeeType().getCode());
        response.setBillingPeriod(bill.getBillingPeriod());
        response.setAmount(bill.getAmount());
        response.setStatus(bill.getStatus());
        response.setDueDate(bill.getDueDate());
        response.setPaidAt(bill.getPaidAt());
        response.setCreatedAt(bill.getCreatedAt());

        List<BillDetail> details = billDetailRepository.findByBill(bill);
        List<BillResponse.BillDetailResponse> detailResponses = details.stream().map(d -> {
            BillResponse.BillDetailResponse dr = new BillResponse.BillDetailResponse();
            dr.setId(d.getId());
            dr.setItemName(d.getItemName());
            dr.setUnitPrice(d.getUnitPrice());
            dr.setQuantity(d.getQuantity());
            dr.setAmount(d.getAmount());
            return dr;
        }).collect(Collectors.toList());
        response.setDetails(detailResponses);

        return response;
    }

    private PaymentRecordResponse convertToPaymentRecordResponse(PaymentRecord record) {
        PaymentRecordResponse response = new PaymentRecordResponse();
        response.setId(record.getId());
        response.setBillId(record.getBill().getId());
        response.setFeeTypeName(record.getBill().getFeeType().getName());
        response.setBillingPeriod(record.getBill().getBillingPeriod());
        response.setAmount(record.getAmount());
        response.setPaymentMethod(record.getPaymentMethod());
        response.setTransactionId(record.getTransactionId());
        response.setPaidAt(record.getPaidAt());
        return response;
    }
}
