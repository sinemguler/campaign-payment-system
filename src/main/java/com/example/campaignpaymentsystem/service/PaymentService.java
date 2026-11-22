package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.PaymentRequest;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;

import java.util.List;

public interface PaymentService {

    PaymentResponse createPayment(PaymentRequest paymentRequest);

    PaymentResponse getPayment(Long id);

    PaymentResponse updatePayment(Long id, PaymentRequest paymentRequest);

    void deletePayment(Long id);

    List<PaymentResponse> getAllPayments();
}
