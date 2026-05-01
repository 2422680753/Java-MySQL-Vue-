package com.property.management.dto;

import com.property.management.entity.PaymentRecord;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRecordResponse {
    private Long id;
    private Long billId;
    private String feeTypeName;
    private String billingPeriod;
    private BigDecimal amount;
    private PaymentRecord.PaymentMethod paymentMethod;
    private String transactionId;
    private LocalDateTime paidAt;
}
