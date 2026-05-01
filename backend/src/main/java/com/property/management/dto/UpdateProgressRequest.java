package com.property.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateProgressRequest {
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    @NotNull(message = "状态不能为空")
    private com.property.management.entity.WorkOrder.Status status;

    @NotBlank(message = "进度描述不能为空")
    private String description;
}
