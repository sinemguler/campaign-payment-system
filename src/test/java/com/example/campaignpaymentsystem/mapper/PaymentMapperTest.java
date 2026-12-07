package com.example.campaignpaymentsystem.mapper;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.Payment;
import com.example.campaignpaymentsystem.enums.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class PaymentMapperTest {
    private PaymentMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new PaymentMapper();
    }

    @Test
    void toResponse_shouldMapPaymentToResponse() {
        Customer customer = new Customer();
        customer.setId(10L);

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setCustomer(customer);
        payment.setAmount(new BigDecimal("250.50"));
        payment.setPaymentDate(LocalDateTime.of(2026, 12, 7, 10, 0));
        payment.setPaymentStatus(PaymentStatus.PENDING);

        PaymentResponse response = mapper.toResponse(payment);

        assertEquals(1L, response.getId());
        assertEquals(10L, response.getCustomerId());
        assertEquals(new BigDecimal("250.50"), response.getAmount());
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 0), response.getPaymentDate());
        assertEquals(PaymentStatus.PENDING, response.getPaymentStatus());
    }

    @Test
    void toResponseList_shouldMapPaymentList() {
        Customer customer = new Customer();
        customer.setId(10L);

        Payment first = new Payment();
        first.setId(1L);
        first.setCustomer(customer);

        Payment second = new Payment();
        second.setId(2L);
        second.setCustomer(customer);

        List<PaymentResponse> responses =
                mapper.toResponseList(List.of(first, second));

        assertEquals(2, responses.size());
        assertEquals(1L, responses.get(0).getId());
        assertEquals(2L, responses.get(1).getId());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsEmpty() {
        List<PaymentResponse> responses = mapper.toResponseList(List.of());

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsNull() {
        List<PaymentResponse> responses = mapper.toResponseList(null);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }
}
