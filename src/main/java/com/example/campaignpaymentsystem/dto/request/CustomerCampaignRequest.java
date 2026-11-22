package com.example.campaignpaymentsystem.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerCampaignRequest {
    @NotNull
    private Long customerId;

    @NotNull
    private Long campaignId;
}
