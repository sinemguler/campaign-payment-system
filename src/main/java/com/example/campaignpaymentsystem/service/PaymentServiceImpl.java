package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.PaymentRequest;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.Payment;
import com.example.campaignpaymentsystem.enums.PaymentStatus;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.PaymentNotFoundException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.mapper.PaymentMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import com.example.campaignpaymentsystem.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final PaymentMapper paymentMapper;
    private final OutboxEventService outboxEventService;

    @Override
    @Transactional
    public PaymentResponse createPayment(PaymentRequest paymentRequest) {
        LocalDateTime now = LocalDateTime.now();
        Customer customer = findCustomerByIdOrThrow(paymentRequest.getCustomerId());
        Payment payment = new Payment();
        payment.setCustomer(customer);
        payment.setPaymentDate(now);
        payment.setAmount(paymentRequest.getAmount());
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);

        Payment savedPayment = paymentRepository.save(payment);

        savePaymentCreatedEventToOutbox(savedPayment, customer);

        return paymentMapper.toResponse(savedPayment);
    }

    @Override
    public PaymentResponse getPayment(Long id) {
        Payment payment = findPaymentByIdOrThrow(id);
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse updatePayment(Long id, PaymentRequest paymentRequest) {
        Payment payment = findPaymentByIdOrThrow(id);
        Customer customer = findCustomerByIdOrThrow(paymentRequest.getCustomerId());

        payment.setCustomer(customer);
        payment.setAmount(paymentRequest.getAmount());
        payment.setUpdatedAt(LocalDateTime.now());

        Payment updatedPayment = paymentRepository.save(payment);

        return paymentMapper.toResponse(updatedPayment);
    }

    @Override
    @Transactional
    public void deletePayment(Long id) {
        findPaymentByIdOrThrow(id);

        paymentRepository.deleteById(id);
    }

    @Override
    public List<PaymentResponse> getAllPayments() {
        List<Payment> payments = paymentRepository.findAll();

        return paymentMapper.toResponseList(payments);
    }

    private Payment findPaymentByIdOrThrow(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
    }

    private Customer findCustomerByIdOrThrow(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException("Customer not found"));
    }

    private void savePaymentCreatedEventToOutbox(Payment payment, Customer customer) {
        PaymentCreatedEvent event = PaymentCreatedEvent.builder()
                .paymentId(payment.getId())
                .customerId(customer.getId())
                .amount(payment.getAmount())
                .paymentStatus(payment.getPaymentStatus().name())
                .paymentDate(payment.getPaymentDate())
                .build();

        outboxEventService.saveEvent("PAYMENT", "PAYMENT_CREATED", KafkaTopics.PAYMENT_CREATED, payment.getId().toString(), event);

    }
}
