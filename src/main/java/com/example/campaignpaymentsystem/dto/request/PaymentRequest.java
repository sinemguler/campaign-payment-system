package com.example.campaignpaymentsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
@Getter
@Setter
public class PaymentRequest {
    @NotNull
    private Long customerId;

    @DecimalMin(value = "0.01")
    @NotNull
    private BigDecimal amount;
}
