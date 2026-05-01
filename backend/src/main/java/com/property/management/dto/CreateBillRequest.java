package com.property.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateBillRequest {
    @NotBlank(message = "房间号不能为空")
    private String roomNumber;

    @NotNull(message = "费用类型ID不能为空")
    private Long feeTypeId;

    @NotBlank(message = "账单周期不能为空")
    private String billingPeriod;

    @NotNull(message = "金额不能为空")
    private BigDecimal amount;

    private String dueDate;

    private List<BillDetailRequest> details;

    @Data
    public static class BillDetailRequest {
        private String itemName;
        private BigDecimal unitPrice;
        private BigDecimal quantity;
        private BigDecimal amount;
    }
}
