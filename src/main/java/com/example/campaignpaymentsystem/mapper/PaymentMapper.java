package com.example.campaignpaymentsystem.mapper;

import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.entity.Payment;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class PaymentMapper {
    
    public PaymentResponse toResponse(Payment payment){
        PaymentResponse paymentResponse = new PaymentResponse();
        paymentResponse.setId(payment.getId());
        paymentResponse.setCustomerId(payment.getCustomer().getId());
        paymentResponse.setAmount(payment.getAmount());
        paymentResponse.setPaymentDate(payment.getPaymentDate());
        paymentResponse.setPaymentStatus(payment.getPaymentStatus());
        paymentResponse.setCreatedAt(payment.getCreatedAt());
        paymentResponse.setUpdatedAt(payment.getUpdatedAt());

        return paymentResponse;
    }

    public List<PaymentResponse> toResponseList(List<Payment> payments){
        if(payments == null || payments.isEmpty()){
            return Collections.emptyList();
        }
        return payments.stream().map(this::toResponse).toList();
    }
    
}
