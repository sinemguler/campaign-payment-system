package com.example.campaignpaymentsystem.dto.response;

import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CustomerCampaignResponse {
    private Long id;
    private Long customerId;
    private Long campaignId;
    private LocalDateTime joinedAt;
    private CustomerCampaignStatus customerCampaignStatus;
}
