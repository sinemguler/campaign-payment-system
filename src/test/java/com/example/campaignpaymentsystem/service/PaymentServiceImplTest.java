package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.PaymentRequest;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.Payment;
import com.example.campaignpaymentsystem.enums.PaymentStatus;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.PaymentNotFoundException;
import com.example.campaignpaymentsystem.kafka.producer.KafkaEventPublisher;
import com.example.campaignpaymentsystem.mapper.PaymentMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import com.example.campaignpaymentsystem.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private KafkaEventPublisher kafkaEventPublisher;
    @Mock
    private OutboxEventService outboxEventService;
    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void createPayment_shouldCreatePaymentSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setCustomer(customer);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setAmount(BigDecimal.valueOf(10L));

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setPaymentStatus(PaymentStatus.PENDING);
        expectedResponse.setCustomerId(customer.getId());

        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setCustomerId(customer.getId());
        paymentRequest.setAmount(BigDecimal.valueOf(10L));

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(paymentMapper.toResponse(payment)).thenReturn(expectedResponse);
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);

        PaymentResponse result = paymentService.createPayment(paymentRequest);

        assertEquals(expectedResponse.getCustomerId(), result.getCustomerId());
        assertEquals(expectedResponse.getPaymentStatus(), result.getPaymentStatus());

        verify(customerRepository).findById(1L);
        verify(paymentRepository).save(any(Payment.class));
        verify(paymentMapper).toResponse(payment);
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(PaymentCreatedEvent.class)
        );
    }

    @Test
    void createPayment_shouldThrowExceptionWhenCustomerNotFound(){
        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setCustomerId(999L);
        paymentRequest.setAmount(BigDecimal.valueOf(10L));
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerNotFoundException.class, () -> paymentService.createPayment(paymentRequest));
        verify(customerRepository).findById(999L);
        verify(paymentRepository, never()).save(any(Payment.class));
        verify(kafkaEventPublisher, never())
                .publish(anyString(), anyString(), any());
    }

    @Test
    void getPayment_shouldReturnPaymentSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setCustomer(customer);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setAmount(BigDecimal.valueOf(10L));

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setPaymentStatus(PaymentStatus.SUCCESS);
        expectedResponse.setCustomerId(customer.getId());

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentMapper.toResponse(payment)).thenReturn(expectedResponse);

        PaymentResponse result = paymentService.getPayment(1L);

        assertEquals(expectedResponse.getCustomerId(), result.getCustomerId());
        assertEquals(expectedResponse.getPaymentStatus(), result.getPaymentStatus());

        verify(paymentRepository).findById(1L);
        verify(paymentMapper).toResponse(payment);
    }

    @Test
    void getPayment_shouldThrowExceptionWhenPaymentNotFound(){
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(PaymentNotFoundException.class, () -> paymentService.getPayment(999L));
        verify(paymentRepository).findById(999L);
    }

    @Test
    void getAllPayments_shouldReturnAllPaymentsSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setCustomer(customer);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setAmount(BigDecimal.valueOf(10L));
        List<Payment> paymentList = new ArrayList<>();
        paymentList.add(payment);

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setPaymentStatus(PaymentStatus.SUCCESS);
        expectedResponse.setCustomerId(customer.getId());

        when(paymentRepository.findAll()).thenReturn(paymentList);
        when(paymentMapper.toResponseList(paymentList)).thenReturn(List.of(expectedResponse));

        List<PaymentResponse> result = paymentService.getAllPayments();

        assertEquals(expectedResponse.getCustomerId(), result.getFirst().getCustomerId());
        assertEquals(expectedResponse.getPaymentStatus(), result.getFirst().getPaymentStatus());

        verify(paymentRepository).findAll();
        verify(paymentMapper).toResponseList(paymentList);
    }

    @Test
    void updatePayment_shouldUpdatePaymentSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setCustomer(customer);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setAmount(BigDecimal.valueOf(10L));

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setPaymentStatus(PaymentStatus.SUCCESS);
        expectedResponse.setCustomerId(customer.getId());

        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setCustomerId(customer.getId());
        paymentRequest.setAmount(BigDecimal.valueOf(10L));

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentMapper.toResponse(payment)).thenReturn(expectedResponse);
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);

        PaymentResponse result = paymentService.updatePayment(1L,paymentRequest);

        assertEquals(expectedResponse.getCustomerId(), result.getCustomerId());
        assertEquals(expectedResponse.getPaymentStatus(), result.getPaymentStatus());

        verify(customerRepository).findById(1L);
        verify(paymentRepository).findById(1L);
        verify(paymentRepository).save(any(Payment.class));
        verify(paymentMapper).toResponse(payment);
    }

    @Test
    void updatePayment_shouldThrowExceptionWhenPaymentNotFound(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setCustomerId(customer.getId());
        paymentRequest.setAmount(BigDecimal.valueOf(10L));

        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(PaymentNotFoundException.class, () -> paymentService.updatePayment(999L, paymentRequest));
        verify(paymentRepository).findById(999L);
    }

    @Test
    void updatePayment_shouldThrowExceptionWhenCustomerNotFound(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("example@example.com");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setAmount(BigDecimal.valueOf(10L));

        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setCustomerId(999L);
        paymentRequest.setAmount(BigDecimal.valueOf(10L));

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerNotFoundException.class, () -> paymentService.updatePayment(1L, paymentRequest));
        verify(paymentRepository).findById(1L);
        verify(customerRepository).findById(999L);
    }

    @Test
    void deletePayment_shouldDeletePaymentSuccessfully(){
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setAmount(BigDecimal.valueOf(10L));

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        paymentService.deletePayment(1L);
        verify(paymentRepository).findById(1L);
        verify(paymentRepository).deleteById(1L);
    }

    @Test
    void deletePayment_shouldThrowExceptionWhenPaymentNotFound(){
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(PaymentNotFoundException.class, () -> paymentService.deletePayment(999L));
        verify(paymentRepository).findById(999L);
    }
}
