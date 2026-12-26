package com.example.campaignpaymentsystem.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @PostMapping("/test/payment-not-found")
    public void paymentNotFound() {
        throw new PaymentNotFoundException("Payment not found");
    }

    @PostMapping("/test/customer-not-found")
    public void customerNotFound() {
        throw new CustomerNotFoundException("Customer not found");
    }

    @PostMapping("/test/campaign-not-found")
    public void campaignNotFound() {
        throw new CampaignNotFoundException("Campaign not found");
    }

    @PostMapping("/test/customer-campaign-not-found")
    public void customerCampaignNotFound() {
        throw new CustomerCampaignNotFoundException("Customer campaign not found");
    }

    @PostMapping("/test/validation")
    public void validation(@Valid @RequestBody TestRequest request) {
    }

    @PostMapping("/test/invalid-campaign")
    public void invalidCampaign() {
        throw new InvalidCampaignException("Invalid campaign");
    }

    @PostMapping("/test/invalid-customer-campaign")
    public void invalidCustomerCampaign() {
        throw new InvalidCustomerCampaignException("Invalid customer campaign");
    }

    @PostMapping("/test/dlt-message-not-found")
    public void dltMessageNotFound() {
        throw new DltMessageNotFoundException("DLT message not found");
    }

    @PostMapping("/test/dlt-replay-failed")
    public void dltReplayFailed() {
        throw new DltReplayFailedException(
                "DLT replay failed",
                new RuntimeException("Kafka publish failed")
        );
    }

    @PostMapping("/test/unexpected-error")
    public void unexpectedError() {
        throw new RuntimeException("Database connection failed");
    }

    static class TestRequest {

        @NotBlank(message = "Name must not be blank")
        @Size(min = 3, message = "Name must contain at least 3 characters")
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
