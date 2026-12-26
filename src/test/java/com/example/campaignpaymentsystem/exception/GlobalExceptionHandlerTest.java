package com.example.campaignpaymentsystem.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TestController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
public class GlobalExceptionHandlerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void handleNotFoundException_shouldReturn404() throws Exception {
        mockMvc.perform(post("/test/payment-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Payment not found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void handleNotFoundException_shouldHandleCustomerNotFound() throws Exception {
        mockMvc.perform(post("/test/customer-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer not found"));
    }

    @Test
    void handleNotFoundException_shouldHandleCampaignNotFound() throws Exception {
        mockMvc.perform(post("/test/campaign-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Campaign not found"));
    }

    @Test
    void handleNotFoundException_shouldHandleCustomerCampaignNotFound() throws Exception {
        mockMvc.perform(post("/test/customer-campaign-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer campaign not found"));
    }

    @Test
    void handleValidationException_shouldReturn400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name.length()").value(2))
                .andExpect(jsonPath("$.errors.name", org.hamcrest.Matchers.containsInAnyOrder(
                        "Name must not be blank",
                        "Name must contain at least 3 characters"
                )))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void handleInvalidCampaignException_shouldReturn400() throws Exception {
        mockMvc.perform(post("/test/invalid-campaign"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid campaign"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void handleInvalidCustomerCampaignException_shouldReturn400() throws Exception {
        mockMvc.perform(post("/test/invalid-customer-campaign"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid customer campaign"));
    }

    @Test
    void handleDltMessageNotFound_shouldReturn404() throws Exception {
        mockMvc.perform(post("/test/dlt-message-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("DLT message not found"));
    }

    @Test
    void handleDltReplayFailed_shouldReturn502() throws Exception {
        mockMvc.perform(post("/test/dlt-replay-failed"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("DLT replay failed"));
    }

    @Test
    void handleUnexpectedException_shouldReturn500() throws Exception {
        mockMvc.perform(post("/test/unexpected-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("An unexpected error occurred"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
