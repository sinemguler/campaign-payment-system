package com.example.campaignpaymentsystem.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerJoinedCampaignEvent {

    private Long customerCampaignId;
    private Long customerId;
    private Long campaignId;
    private LocalDateTime joinedAt;
}