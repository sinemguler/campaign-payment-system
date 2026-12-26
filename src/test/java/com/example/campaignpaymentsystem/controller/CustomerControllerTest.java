package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createCustomer_shouldCreateCustomerSuccessfully() throws Exception {
        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Test User");
        customerRequest.setEmail("test@example.com");
        customerRequest.setPhone("5551234567");
        customerRequest.setAddress("Istanbul");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test User");
        expectedResponse.setEmail("test@example.com");
        expectedResponse.setPhone("5551234567");

        when(customerService.createCustomer(any(CustomerRequest.class))).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.phone").value("5551234567"));

        verify(customerService).createCustomer(any(CustomerRequest.class));
    }

    @Test
    void getCustomer_shouldReturnCustomerSuccessfully() throws Exception {
        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test User");
        expectedResponse.setEmail("test@example.com");
        expectedResponse.setPhone("5551234567");

        when(customerService.getCustomer(1L))
                .thenReturn(expectedResponse);

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.phone").value("5551234567"));

        verify(customerService).getCustomer(1L);
    }

    @Test
    void getCustomer_shouldReturnNotFoundWhenCustomerDoesNotExist() throws Exception {

        when(customerService.getCustomer(999L))
                .thenThrow(new CustomerNotFoundException("Customer not found"));

        mockMvc.perform(get("/api/customers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Customer not found"));

        verify(customerService).getCustomer(999L);
    }

    @Test
    void createCustomer_shouldReturnBadRequestWhenValidationFails() throws Exception {

        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("");
        customerRequest.setEmail("invalid-email");
        customerRequest.setPhone("");
        customerRequest.setBirthDate(null);

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.birthDate").exists());

        verifyNoInteractions(customerService);
    }

    @Test
    void getAllCustomers_shouldReturnAllCustomersSuccessfully() throws Exception {

        CustomerResponse customer1 = new CustomerResponse();
        customer1.setId(1L);
        customer1.setName("Test User");
        customer1.setEmail("test@example.com");
        customer1.setPhone("5551234567");

        CustomerResponse customer2 = new CustomerResponse();
        customer2.setId(2L);
        customer2.setName("Test User 2");
        customer2.setEmail("test2@example.com");
        customer2.setPhone("5559876543");

        when(customerService.getAllCustomers())
                .thenReturn(List.of(customer1, customer2));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Test User"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Test User 2"));

        verify(customerService).getAllCustomers();
    }

    @Test
    void updateCustomer_shouldUpdateCustomerSuccessfully() throws Exception {

        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Updated User");
        customerRequest.setEmail("updated@example.com");
        customerRequest.setPhone("5551112233");
        customerRequest.setAddress("Ankara");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Updated User");
        expectedResponse.setEmail("updated@example.com");
        expectedResponse.setPhone("5551112233");
        expectedResponse.setAddress("Ankara");
        expectedResponse.setBirthDate(LocalDate.of(1995, 5, 10));

        when(customerService.updateCustomer(
                eq(1L),
                any(CustomerRequest.class)
        )).thenReturn(expectedResponse);

        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Updated User"))
                .andExpect(jsonPath("$.email").value("updated@example.com"))
                .andExpect(jsonPath("$.phone").value("5551112233"))
                .andExpect(jsonPath("$.address").value("Ankara"));

        verify(customerService).updateCustomer(
                eq(1L),
                any(CustomerRequest.class)
        );
    }

    @Test
    void updateCustomer_shouldReturnNotFoundWhenCustomerDoesNotExist() throws Exception {

        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Updated User");
        customerRequest.setEmail("updated@example.com");
        customerRequest.setPhone("5551112233");
        customerRequest.setAddress("Ankara");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        when(customerService.updateCustomer(
                eq(999L),
                any(CustomerRequest.class)
        )).thenThrow(new CustomerNotFoundException("Customer not found"));

        mockMvc.perform(put("/api/customers/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Customer not found"));

        verify(customerService).updateCustomer(
                eq(999L),
                any(CustomerRequest.class)
        );
    }

    @Test
    void deleteCustomer_shouldDeleteCustomerSuccessfully() throws Exception {

        doNothing().when(customerService).deleteCustomer(1L);

        mockMvc.perform(delete("/api/customers/1"))
                .andExpect(status().isNoContent());

        verify(customerService).deleteCustomer(1L);
    }

    @Test
    void deleteCustomer_shouldReturnNotFoundWhenCustomerDoesNotExist() throws Exception {

        doThrow(new CustomerNotFoundException("Customer not found"))
                .when(customerService)
                .deleteCustomer(999L);

        mockMvc.perform(delete("/api/customers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Customer not found"));

        verify(customerService).deleteCustomer(999L);
    }

}
