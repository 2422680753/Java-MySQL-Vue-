package com.property.management.dto;

import com.property.management.entity.RepairOrder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class RepairOrderRequest {
    @NotBlank(message = "标题不能为空")
    private String title;

    private String description;

    private RepairOrder.Priority priority = RepairOrder.Priority.MEDIUM;

    private String location;

    private List<String> imageUrls;
}
