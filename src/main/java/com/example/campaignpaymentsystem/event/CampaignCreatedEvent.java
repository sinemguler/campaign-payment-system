package com.example.campaignpaymentsystem.event;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CampaignCreatedEvent {
    private Long campaignId;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;
}
