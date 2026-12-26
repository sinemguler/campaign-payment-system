package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.PaymentRequest;
import com.example.campaignpaymentsystem.dto.response.PaymentResponse;
import com.example.campaignpaymentsystem.enums.PaymentStatus;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.PaymentNotFoundException;
import com.example.campaignpaymentsystem.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createPayment_shouldCreatePaymentSuccessfully() throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(1L);
        request.setAmount(new BigDecimal("250.00"));

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCustomerId(1L);
        expectedResponse.setAmount(new BigDecimal("250.00"));
        expectedResponse.setPaymentDate(
                LocalDateTime.of(2026, 10, 2, 15, 30));
        expectedResponse.setPaymentStatus(PaymentStatus.PENDING);

        when(paymentService.createPayment(any(PaymentRequest.class)))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.amount").value(250.00))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"));

        verify(paymentService)
                .createPayment(any(PaymentRequest.class));
    }

    @Test
    void getPayment_shouldReturnPaymentSuccessfully() throws Exception {

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCustomerId(1L);
        expectedResponse.setAmount(new BigDecimal("250.00"));
        expectedResponse.setPaymentStatus(PaymentStatus.SUCCESS);

        when(paymentService.getPayment(1L))
                .thenReturn(expectedResponse);

        mockMvc.perform(get("/api/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.amount").value(250.00))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        verify(paymentService).getPayment(1L);
    }

    @Test
    void getPayment_shouldReturnNotFoundWhenPaymentDoesNotExist()
            throws Exception {

        when(paymentService.getPayment(999L))
                .thenThrow(new PaymentNotFoundException(
                        "Payment not found"));

        mockMvc.perform(get("/api/payments/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Payment not found"));

        verify(paymentService).getPayment(999L);
    }

    @Test
    void getAllPayments_shouldReturnAllSuccessfully()
            throws Exception {

        PaymentResponse payment1 = new PaymentResponse();
        payment1.setId(1L);
        payment1.setCustomerId(1L);
        payment1.setAmount(new BigDecimal("250.00"));
        payment1.setPaymentStatus(PaymentStatus.SUCCESS);

        PaymentResponse payment2 = new PaymentResponse();
        payment2.setId(2L);
        payment2.setCustomerId(2L);
        payment2.setAmount(new BigDecimal("500.00"));
        payment2.setPaymentStatus(PaymentStatus.PENDING);

        when(paymentService.getAllPayments())
                .thenReturn(List.of(payment1, payment2));

        mockMvc.perform(get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].customerId").value(1))
                .andExpect(jsonPath("$[0].amount").value(250.00))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].customerId").value(2))
                .andExpect(jsonPath("$[1].amount").value(500.00));

        verify(paymentService).getAllPayments();
    }

    @Test
    void updatePayment_shouldUpdatePaymentSuccessfully()
            throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(1L);
        request.setAmount(new BigDecimal("750.00"));

        PaymentResponse expectedResponse = new PaymentResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCustomerId(1L);
        expectedResponse.setAmount(new BigDecimal("750.00"));
        expectedResponse.setPaymentStatus(PaymentStatus.SUCCESS);

        when(paymentService.updatePayment(
                eq(1L),
                any(PaymentRequest.class)))
                .thenReturn(expectedResponse);

        mockMvc.perform(put("/api/payments/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.amount").value(750.00))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        verify(paymentService)
                .updatePayment(eq(1L), any(PaymentRequest.class));
    }


    @Test
    void updatePayment_shouldReturnNotFoundWhenPaymentDoesNotExist()
            throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(1L);
        request.setAmount(new BigDecimal("750.00"));

        when(paymentService.updatePayment(
                eq(999L),
                any(PaymentRequest.class)))
                .thenThrow(new PaymentNotFoundException(
                        "Payment not found"));

        mockMvc.perform(put("/api/payments/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Payment not found"));

        verify(paymentService)
                .updatePayment(eq(999L), any(PaymentRequest.class));
    }

    @Test
    void updatePayment_shouldReturnNotFoundWhenCustomerDoesNotExist()
            throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(999L);
        request.setAmount(new BigDecimal("750.00"));

        when(paymentService.updatePayment(
                eq(1L),
                any(PaymentRequest.class)))
                .thenThrow(new CustomerNotFoundException(
                        "Customer not found"));

        mockMvc.perform(put("/api/payments/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Customer not found"));

        verify(paymentService)
                .updatePayment(eq(1L), any(PaymentRequest.class));
    }

    @Test
    void deletePayment_shouldDeleteSuccessfully()
            throws Exception {

        doNothing()
                .when(paymentService)
                .deletePayment(1L);

        mockMvc.perform(delete("/api/payments/1"))
                .andExpect(status().isNoContent());

        verify(paymentService)
                .deletePayment(1L);
    }

    @Test
    void deletePayment_shouldReturnNotFoundWhenPaymentDoesNotExist()
            throws Exception {

        doThrow(new PaymentNotFoundException(
                "Payment not found"))
                .when(paymentService)
                .deletePayment(999L);

        mockMvc.perform(delete("/api/payments/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Payment not found"));

        verify(paymentService)
                .deletePayment(999L);
    }

    @Test
    void createPayment_shouldReturnBadRequestWhenValidationFails()
            throws Exception {

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(null);
        request.setAmount(BigDecimal.ZERO);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.amount").exists());

        verifyNoInteractions(paymentService);
    }
}
