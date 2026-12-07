package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CustomerCampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import com.example.campaignpaymentsystem.exception.CustomerCampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.InvalidCustomerCampaignException;
import com.example.campaignpaymentsystem.service.CustomerCampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerCampaignController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CustomerCampaignControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerCampaignService customerCampaignService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void joinCampaign_shouldJoinCampaignSuccessfully() throws Exception {

        CustomerCampaignRequest request = new CustomerCampaignRequest();
        request.setCustomerId(1L);
        request.setCampaignId(1L);

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCustomerId(1L);
        expectedResponse.setCampaignId(1L);
        expectedResponse.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);

        when(customerCampaignService.joinCampaign(any(CustomerCampaignRequest.class))).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/customer-campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.campaignId").value(1))
                .andExpect(jsonPath("$.customerCampaignStatus").value("ACTIVE"));

        verify(customerCampaignService).joinCampaign(any(CustomerCampaignRequest.class));

    }

    @Test
    void getCustomerCampaign_shouldReturnCustomerCampaignSuccessfully() throws Exception {

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCustomerId(1L);
        expectedResponse.setCampaignId(1L);
        expectedResponse.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);

        when(customerCampaignService.getCustomerCampaign(1L))
                .thenReturn(expectedResponse);

        mockMvc.perform(get("/api/customer-campaigns/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.campaignId").value(1))
                .andExpect(jsonPath("$.customerCampaignStatus").value("ACTIVE"));

        verify(customerCampaignService).getCustomerCampaign(1L);
    }

    @Test
    void getCustomerCampaign_shouldReturnNotFoundWhenCustomerCampaignDoesNotExist()
            throws Exception {

        when(customerCampaignService.getCustomerCampaign(999L))
                .thenThrow(new CustomerCampaignNotFoundException(
                        "Customer campaign not found"));

        mockMvc.perform(get("/api/customer-campaigns/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Customer campaign not found"));

        verify(customerCampaignService).getCustomerCampaign(999L);
    }

    @Test
    void getAllCustomerCampaigns_shouldReturnAllSuccessfully()
            throws Exception {

        CustomerCampaignResponse customerCampaign1 =
                new CustomerCampaignResponse();

        customerCampaign1.setId(1L);
        customerCampaign1.setCustomerId(1L);
        customerCampaign1.setCampaignId(1L);
        customerCampaign1.setCustomerCampaignStatus(
                CustomerCampaignStatus.ACTIVE);

        CustomerCampaignResponse customerCampaign2 =
                new CustomerCampaignResponse();

        customerCampaign2.setId(2L);
        customerCampaign2.setCustomerId(2L);
        customerCampaign2.setCampaignId(2L);
        customerCampaign2.setCustomerCampaignStatus(
                CustomerCampaignStatus.ACTIVE);

        when(customerCampaignService.getAllCustomerCampaigns())
                .thenReturn(List.of(customerCampaign1, customerCampaign2));

        mockMvc.perform(get("/api/customer-campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].customerId").value(1))
                .andExpect(jsonPath("$[0].campaignId").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].customerId").value(2))
                .andExpect(jsonPath("$[1].campaignId").value(2));

        verify(customerCampaignService).getAllCustomerCampaigns();
    }

    @Test
    void deleteCustomerCampaign_shouldDeleteSuccessfully()
            throws Exception {

        doNothing()
                .when(customerCampaignService)
                .deleteCustomerCampaign(1L);

        mockMvc.perform(delete("/api/customer-campaigns/1"))
                .andExpect(status().isOk());

        verify(customerCampaignService)
                .deleteCustomerCampaign(1L);
    }

    @Test
    void deleteCustomerCampaign_shouldReturnNotFoundWhenDoesNotExist()
            throws Exception {

        doThrow(new CustomerCampaignNotFoundException(
                "Customer campaign not found"))
                .when(customerCampaignService)
                .deleteCustomerCampaign(999L);

        mockMvc.perform(delete("/api/customer-campaigns/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Customer campaign not found"));

        verify(customerCampaignService)
                .deleteCustomerCampaign(999L);
    }

    @Test
    void joinCampaign_shouldReturnBadRequestWhenValidationFails()
            throws Exception {

        CustomerCampaignRequest request =
                new CustomerCampaignRequest();

        request.setCustomerId(null);
        request.setCampaignId(null);

        mockMvc.perform(post("/api/customer-campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.campaignId").exists());

        verifyNoInteractions(customerCampaignService);
    }

    @Test
    void joinCampaign_shouldReturnBadRequestWhenCustomerCampaignIsInvalid()
            throws Exception {

        CustomerCampaignRequest request = new CustomerCampaignRequest();
        request.setCustomerId(1L);
        request.setCampaignId(1L);

        when(customerCampaignService.joinCampaign(
                any(CustomerCampaignRequest.class)))
                .thenThrow(new InvalidCustomerCampaignException(
                        "Customer is not eligible for this campaign"));

        mockMvc.perform(post("/api/customer-campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Customer is not eligible for this campaign"));

        verify(customerCampaignService)
                .joinCampaign(any(CustomerCampaignRequest.class));
    }



}
