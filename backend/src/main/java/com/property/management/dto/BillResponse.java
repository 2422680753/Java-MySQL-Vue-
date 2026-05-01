package com.property.management.dto;

import com.property.management.entity.Bill;
import com.property.management.entity.PaymentRecord;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class BillResponse {
    private Long id;
    private String feeTypeName;
    private String feeTypeCode;
    private String billingPeriod;
    private BigDecimal amount;
    private Bill.Status status;
    private LocalDate dueDate;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
    private List<BillDetailResponse> details;

    @Data
    public static class BillDetailResponse {
        private Long id;
        private String itemName;
        private BigDecimal unitPrice;
        private BigDecimal quantity;
        private BigDecimal amount;
    }
}
