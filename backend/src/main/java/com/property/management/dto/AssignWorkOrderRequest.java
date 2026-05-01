package com.property.management.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignWorkOrderRequest {
    @NotNull(message = "报修单ID不能为空")
    private Long repairOrderId;

    @NotNull(message = "分配对象不能为空")
    private Long assignedToStaffId;
}
