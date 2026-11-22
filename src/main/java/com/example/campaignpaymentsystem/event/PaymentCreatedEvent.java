package com.example.campaignpaymentsystem.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentCreatedEvent {
    private Long paymentId;
    private Long customerId;
    private BigDecimal amount;
    private String paymentStatus;
    private LocalDateTime paymentDate;
}
