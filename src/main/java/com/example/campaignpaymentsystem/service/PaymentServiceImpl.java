package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.PaymentRequest;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.Payment;
import com.example.campaignpaymentsystem.enums.PaymentStatus;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.PaymentNotFoundException;
import com.example.campaignpaymentsystem.kafka.KafkaEventPublisher;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.mapper.PaymentMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import com.example.campaignpaymentsystem.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService{

    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final PaymentMapper paymentMapper;
    //private final KafkaEventPublisher kafkaEventPublisher;
    private final OutboxEventService outboxEventService;

    @Override
    @Transactional
    public PaymentResponse createPayment(PaymentRequest paymentRequest) {
        Optional<Customer> customerOptional = customerRepository.findById(paymentRequest.getCustomerId());

        if(customerOptional.isEmpty()){
            throw new CustomerNotFoundException("Customer not found");
        }

        Customer customer = customerOptional.get();
        Payment payment = new Payment();
        payment.setCustomer(customer);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setAmount(paymentRequest.getAmount());
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setUpdatedAt(LocalDateTime.now());

        Payment savedPayment = paymentRepository.save(payment);

        PaymentCreatedEvent event = PaymentCreatedEvent.builder()
                .paymentId(savedPayment.getId())
                .customerId(customer.getId())
                .amount(savedPayment.getAmount())
                .paymentStatus(savedPayment.getPaymentStatus().name())
                .paymentDate(savedPayment.getPaymentDate())
                .build();

        //kafkaEventPublisher.publish(KafkaTopics.PAYMENT_CREATED, savedPayment.getId().toString(), event);

        outboxEventService.saveEvent("PAYMENT", "PAYMENT_CREATED", KafkaTopics.PAYMENT_CREATED, savedPayment.getId().toString(), event);

        return paymentMapper.toResponse(savedPayment);
    }

    @Override
    public PaymentResponse getPayment(Long id) {
        Optional<Payment> paymentOptional = paymentRepository.findById(id);

        if(paymentOptional.isEmpty()){
            throw new PaymentNotFoundException("Payment not found");
        }

        Payment payment = paymentOptional.get();
        return paymentMapper.toResponse(payment);
    }

    @Override
    public PaymentResponse updatePayment(Long id, PaymentRequest paymentRequest) {
        Payment payment = paymentRepository.findById(id).orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
        Customer customer= customerRepository.findById(paymentRequest.getCustomerId()).orElseThrow(() -> new CustomerNotFoundException("Customer not found"));

        payment.setCustomer(customer);
        payment.setAmount(paymentRequest.getAmount());
        payment.setUpdatedAt(LocalDateTime.now());

        Payment updatedPayment = paymentRepository.save(payment);

        return paymentMapper.toResponse(updatedPayment);
    }

    @Override
    public void deletePayment(Long id) {
        Optional<Payment> paymentOptional = paymentRepository.findById(id);

        if(paymentOptional.isEmpty()){
            throw new PaymentNotFoundException("Payment not found");
        }

        paymentRepository.deleteById(id);
    }

    @Override
    public List<PaymentResponse> getAllPayments() {
        List<Payment> payments = paymentRepository.findAll();
        List<PaymentResponse> paymentResponses = new ArrayList<>();

        for(Payment payment : payments){
            paymentResponses.add(paymentMapper.toResponse(payment));
        }
        return paymentResponses;
    }
}
