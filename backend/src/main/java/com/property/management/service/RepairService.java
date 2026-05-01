package com.property.management.service;

import com.property.management.dto.*;
import com.property.management.entity.*;
import com.property.management.lock.DistributedLock;
import com.property.management.lock.LockAcquisitionException;
import com.property.management.repository.*;
import com.property.management.websocket.WebSocketMessage;
import com.property.management.websocket.WebSocketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RepairService {

    @Autowired
    private RepairOrderRepository repairOrderRepository;

    @Autowired
    private RepairImageRepository repairImageRepository;

    @Autowired
    private WorkOrderRepository workOrderRepository;

    @Autowired
    private WorkOrderProgressRepository workOrderProgressRepository;

    @Autowired
    private OwnerRepository ownerRepository;

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DistributedLock distributedLock;

    @Autowired
    private WebSocketService webSocketService;

    private static final String LOCK_PREFIX = "repair:order:";
    private static final long LOCK_WAIT_TIME = 3;
    private static final long LOCK_LEASE_TIME = 10;
    private static final TimeUnit LOCK_TIME_UNIT = TimeUnit.SECONDS;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public RepairOrderResponse createRepairOrder(String username, RepairOrderRequest request) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        RepairOrder repairOrder = new RepairOrder();
        repairOrder.setOwner(owner);
        repairOrder.setTitle(request.getTitle());
        repairOrder.setDescription(request.getDescription());
        repairOrder.setPriority(request.getPriority());
        repairOrder.setLocation(request.getLocation());
        repairOrder.setStatus(RepairOrder.Status.PENDING);

        RepairOrder savedOrder = repairOrderRepository.save(repairOrder);

        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            for (String imageUrl : request.getImageUrls()) {
                RepairImage image = new RepairImage();
                image.setRepairOrder(savedOrder);
                image.setImageUrl(imageUrl);
                repairImageRepository.save(image);
            }
        }

        log.info("创建报修单成功，ID: {}", savedOrder.getId());
        return convertToResponse(savedOrder);
    }

    public List<RepairOrderResponse> getOwnerRepairOrders(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Owner owner = ownerRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("业主信息不存在"));

        List<RepairOrder> orders = repairOrderRepository.findByOwnerOrderByCreatedAtDesc(owner);
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    public List<RepairOrderResponse> getAllRepairOrders() {
        List<RepairOrder> orders = repairOrderRepository.findAll();
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    public List<RepairOrderResponse> getPendingRepairOrders() {
        List<RepairOrder> orders = repairOrderRepository.findByStatus(RepairOrder.Status.PENDING);
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    public RepairOrderResponse getRepairOrderDetail(Long repairOrderId) {
        RepairOrder repairOrder = repairOrderRepository.findById(repairOrderId)
            .orElseThrow(() -> new RuntimeException("报修单不存在"));
        return convertToResponse(repairOrder);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE, rollbackFor = Exception.class)
    public RepairOrderResponse assignWorkOrder(String username, AssignWorkOrderRequest request) {
        String lockKey = LOCK_PREFIX + request.getRepairOrderId();
        
        try {
            return distributedLock.executeWithLock(
                lockKey,
                LOCK_WAIT_TIME,
                LOCK_LEASE_TIME,
                LOCK_TIME_UNIT,
                () -> doAssignWorkOrder(username, request),
                "工单分配中，请稍后重试"
            );
        } catch (LockAcquisitionException e) {
            log.error("获取分布式锁失败，lockKey: {}", lockKey, e);
            throw e;
        }
    }

    private RepairOrderResponse doAssignWorkOrder(String username, AssignWorkOrderRequest request) {
        log.info("开始分配工单，repairOrderId: {}, assignedToStaffId: {}", 
            request.getRepairOrderId(), request.getAssignedToStaffId());

        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Staff assignedBy = staffRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("物业人员信息不存在"));

        RepairOrder repairOrder = repairOrderRepository.findById(request.getRepairOrderId())
            .orElseThrow(() -> new RuntimeException("报修单不存在"));

        if (repairOrder.getStatus() != RepairOrder.Status.PENDING) {
            throw new RuntimeException("该报修单已被分配或处理，当前状态: " + repairOrder.getStatus());
        }

        Optional<WorkOrder> existingWorkOrder = workOrderRepository.findByRepairOrder(repairOrder);
        if (existingWorkOrder.isPresent()) {
            throw new RuntimeException("该报修单已存在工单，请勿重复派单");
        }

        Staff assignedTo = staffRepository.findById(request.getAssignedToStaffId())
            .orElseThrow(() -> new RuntimeException("分配对象不存在"));

        WorkOrder workOrder = new WorkOrder();
        workOrder.setRepairOrder(repairOrder);
        workOrder.setAssignedTo(assignedTo);
        workOrder.setAssignedBy(assignedBy);
        workOrder.setStatus(WorkOrder.Status.ASSIGNED);

        workOrder = workOrderRepository.save(workOrder);

        repairOrder.setStatus(RepairOrder.Status.ASSIGNED);
        repairOrderRepository.save(repairOrder);

        WorkOrderProgress progress = new WorkOrderProgress();
        progress.setWorkOrder(workOrder);
        progress.setStatus(WorkOrder.Status.ASSIGNED);
        progress.setDescription("工单已分配给：" + assignedTo.getUser().getRealName());
        progress.setCreatedBy(user);
        workOrderProgressRepository.save(progress);

        log.info("工单分配成功，workOrderId: {}, assignedTo: {}", 
            workOrder.getId(), assignedTo.getUser().getRealName());

        RepairOrderResponse response = convertToResponse(repairOrder);

        try {
            webSocketService.notifyWorkOrderAssigned(
                workOrder.getId(),
                assignedTo.getUser().getId(),
                response
            );
            
            webSocketService.notifyRepairStatusUpdate(repairOrder.getId(), response);
            log.info("WebSocket消息推送成功");
        } catch (Exception e) {
            log.error("WebSocket消息推送失败", e);
        }

        return response;
    }

    public List<RepairOrderResponse> getMyWorkOrders(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        Staff staff = staffRepository.findByUserId(user.getId())
            .orElseThrow(() -> new RuntimeException("物业人员信息不存在"));

        List<WorkOrder> workOrders = workOrderRepository.findByAssignedToOrderByCreatedAtDesc(staff);
        return workOrders.stream()
            .map(wo -> convertToResponse(wo.getRepairOrder()))
            .collect(Collectors.toList());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public RepairOrderResponse updateWorkOrderProgress(String username, UpdateProgressRequest request) {
        log.info("更新工单进度，workOrderId: {}, status: {}", 
            request.getWorkOrderId(), request.getStatus());

        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        WorkOrder workOrder = workOrderRepository.findById(request.getWorkOrderId())
            .orElseThrow(() -> new RuntimeException("工单不存在"));

        if (request.getStatus() == null) {
            throw new RuntimeException("状态不能为空");
        }

        if (workOrder.getStatus() == WorkOrder.Status.COMPLETED) {
            throw new RuntimeException("工单已完成，无法更新进度");
        }

        if (request.getStatus() == WorkOrder.Status.COMPLETED) {
            workOrder.setCompletedAt(LocalDateTime.now());
            workOrder.getRepairOrder().setStatus(RepairOrder.Status.COMPLETED);
        } else if (request.getStatus() == WorkOrder.Status.IN_PROGRESS) {
            if (workOrder.getStatus() == WorkOrder.Status.COMPLETED) {
                throw new RuntimeException("已完成的工单不能重新处理");
            }
            workOrder.getRepairOrder().setStatus(RepairOrder.Status.IN_PROGRESS);
        }

        workOrder.setStatus(request.getStatus());
        workOrderRepository.save(workOrder);
        repairOrderRepository.save(workOrder.getRepairOrder());

        WorkOrderProgress progress = new WorkOrderProgress();
        progress.setWorkOrder(workOrder);
        progress.setStatus(request.getStatus());
        progress.setDescription(request.getDescription());
        progress.setCreatedBy(user);
        workOrderProgressRepository.save(progress);

        log.info("工单进度更新成功，workOrderId: {}, status: {}", 
            workOrder.getId(), request.getStatus());

        RepairOrderResponse response = convertToResponse(workOrder.getRepairOrder());

        try {
            webSocketService.notifyWorkOrderProgress(workOrder.getId(), response);
            webSocketService.notifyRepairStatusUpdate(workOrder.getRepairOrder().getId(), response);
        } catch (Exception e) {
            log.error("WebSocket消息推送失败", e);
        }

        return response;
    }

    public List<Staff> getAllStaff() {
        return staffRepository.findAll();
    }

    private RepairOrderResponse convertToResponse(RepairOrder repairOrder) {
        RepairOrderResponse response = new RepairOrderResponse();
        response.setId(repairOrder.getId());
        response.setTitle(repairOrder.getTitle());
        response.setDescription(repairOrder.getDescription());
        response.setStatus(repairOrder.getStatus());
        response.setPriority(repairOrder.getPriority());
        response.setLocation(repairOrder.getLocation());
        response.setCreatedAt(repairOrder.getCreatedAt());
        response.setUpdatedAt(repairOrder.getUpdatedAt());

        List<String> imageUrls = repairImageRepository.findByRepairOrder(repairOrder)
            .stream()
            .map(RepairImage::getImageUrl)
            .collect(Collectors.toList());
        response.setImageUrls(imageUrls);

        Owner owner = repairOrder.getOwner();
        RepairOrderResponse.OwnerInfo ownerInfo = new RepairOrderResponse.OwnerInfo();
        ownerInfo.setId(owner.getId());
        ownerInfo.setRealName(owner.getUser().getRealName());
        ownerInfo.setPhone(owner.getUser().getPhone());
        ownerInfo.setRoomNumber(owner.getRoomNumber());
        ownerInfo.setBuilding(owner.getBuilding());
        response.setOwner(ownerInfo);

        Optional<WorkOrder> workOrderOpt = workOrderRepository.findByRepairOrder(repairOrder);
        if (workOrderOpt.isPresent()) {
            WorkOrder workOrder = workOrderOpt.get();
            RepairOrderResponse.WorkOrderInfo workOrderInfo = new RepairOrderResponse.WorkOrderInfo();
            workOrderInfo.setId(workOrder.getId());
            workOrderInfo.setStatus(workOrder.getStatus());
            workOrderInfo.setAssignedAt(workOrder.getAssignedAt());
            workOrderInfo.setCompletedAt(workOrder.getCompletedAt());

            RepairOrderResponse.StaffInfo assignedToInfo = new RepairOrderResponse.StaffInfo();
            assignedToInfo.setId(workOrder.getAssignedTo().getId());
            assignedToInfo.setRealName(workOrder.getAssignedTo().getUser().getRealName());
            assignedToInfo.setPhone(workOrder.getAssignedTo().getUser().getPhone());
            assignedToInfo.setDepartment(workOrder.getAssignedTo().getDepartment());
            assignedToInfo.setPosition(workOrder.getAssignedTo().getPosition());
            workOrderInfo.setAssignedTo(assignedToInfo);

            RepairOrderResponse.StaffInfo assignedByInfo = new RepairOrderResponse.StaffInfo();
            assignedByInfo.setId(workOrder.getAssignedBy().getId());
            assignedByInfo.setRealName(workOrder.getAssignedBy().getUser().getRealName());
            assignedByInfo.setPhone(workOrder.getAssignedBy().getUser().getPhone());
            assignedByInfo.setDepartment(workOrder.getAssignedBy().getDepartment());
            assignedByInfo.setPosition(workOrder.getAssignedBy().getPosition());
            workOrderInfo.setAssignedBy(assignedByInfo);

            List<WorkOrderProgress> progressList = workOrderProgressRepository.findByWorkOrderOrderByCreatedAtAsc(workOrder);
            List<RepairOrderResponse.ProgressInfo> progressInfoList = progressList.stream().map(p -> {
                RepairOrderResponse.ProgressInfo pInfo = new RepairOrderResponse.ProgressInfo();
                pInfo.setId(p.getId());
                pInfo.setStatus(p.getStatus());
                pInfo.setDescription(p.getDescription());
                pInfo.setCreatedByName(p.getCreatedBy().getRealName());
                pInfo.setCreatedAt(p.getCreatedAt());
                return pInfo;
            }).collect(Collectors.toList());
            workOrderInfo.setProgressList(progressInfoList);

            response.setWorkOrder(workOrderInfo);
        }

        return response;
    }
}
