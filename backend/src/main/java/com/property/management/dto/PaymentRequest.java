package com.property.management.dto;

import com.property.management.entity.PaymentRecord;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentRequest {
    @NotNull(message = "账单ID不能为空")
    private Long billId;

    @NotNull(message = "支付方式不能为空")
    private PaymentRecord.PaymentMethod paymentMethod;

    private String transactionId;
}
