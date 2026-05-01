package com.property.management.service;

import com.property.management.dto.*;
import com.property.management.entity.*;
import com.property.management.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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

    @Transactional
    public PaymentRecordResponse payBill(String username, PaymentRequest request) {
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
            throw new RuntimeException("账单已支付");
        }

        PaymentRecord paymentRecord = new PaymentRecord();
        paymentRecord.setOwner(owner);
        paymentRecord.setBill(bill);
        paymentRecord.setAmount(bill.getAmount());
        paymentRecord.setPaymentMethod(request.getPaymentMethod());
        paymentRecord.setTransactionId(request.getTransactionId() != null ? 
            request.getTransactionId() : UUID.randomUUID().toString());
        paymentRecord.setPaidAt(LocalDateTime.now());

        paymentRecordRepository.save(paymentRecord);

        bill.setStatus(Bill.Status.PAID);
        bill.setPaidAt(LocalDateTime.now());
        billRepository.save(bill);

        return convertToPaymentRecordResponse(paymentRecord);
    }

    @Transactional
    public BillResponse createBill(CreateBillRequest request) {
        Owner owner = ownerRepository.findByRoomNumber(request.getRoomNumber())
            .orElseThrow(() -> new RuntimeException("业主不存在"));

        FeeType feeType = feeTypeRepository.findById(request.getFeeTypeId())
            .orElseThrow(() -> new RuntimeException("费用类型不存在"));

        Bill bill = new Bill();
        bill.setOwner(owner);
        bill.setFeeType(feeType);
        bill.setBillingPeriod(request.getBillingPeriod());
        bill.setAmount(request.getAmount());
        bill.setStatus(Bill.Status.PENDING);
        
        if (request.getDueDate() != null) {
            bill.setDueDate(LocalDate.parse(request.getDueDate(), DateTimeFormatter.ISO_LOCAL_DATE));
        }

        Bill savedBill = billRepository.save(bill);

        if (request.getDetails() != null && !request.getDetails().isEmpty()) {
            for (CreateBillRequest.BillDetailRequest detailReq : request.getDetails()) {
                BillDetail detail = new BillDetail();
                detail.setBill(savedBill);
                detail.setItemName(detailReq.getItemName());
                detail.setUnitPrice(detailReq.getUnitPrice());
                detail.setQuantity(detailReq.getQuantity());
                detail.setAmount(detailReq.getAmount());
                billDetailRepository.save(detail);
            }
        }

        return convertToBillResponse(savedBill);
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
