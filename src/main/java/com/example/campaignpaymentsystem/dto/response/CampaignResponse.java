package com.example.campaignpaymentsystem.dto.response;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class CampaignResponse {

    private Long id;
    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer minAge;
    private Integer maxAge;
    private CampaignStatus campaignStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
