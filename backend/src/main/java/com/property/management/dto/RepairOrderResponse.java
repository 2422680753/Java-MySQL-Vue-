package com.property.management.dto;

import com.property.management.entity.RepairOrder;
import com.property.management.entity.WorkOrder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class RepairOrderResponse {
    private Long id;
    private String title;
    private String description;
    private RepairOrder.Status status;
    private RepairOrder.Priority priority;
    private String location;
    private List<String> imageUrls;
    private OwnerInfo owner;
    private WorkOrderInfo workOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    public static class OwnerInfo {
        private Long id;
        private String realName;
        private String phone;
        private String roomNumber;
        private String building;
    }

    @Data
    public static class WorkOrderInfo {
        private Long id;
        private WorkOrder.Status status;
        private StaffInfo assignedTo;
        private StaffInfo assignedBy;
        private LocalDateTime assignedAt;
        private LocalDateTime completedAt;
        private List<ProgressInfo> progressList;
    }

    @Data
    public static class StaffInfo {
        private Long id;
        private String realName;
        private String phone;
        private String department;
        private String position;
    }

    @Data
    public static class ProgressInfo {
        private Long id;
        private WorkOrder.Status status;
        private String description;
        private String createdByName;
        private LocalDateTime createdAt;
    }
}
