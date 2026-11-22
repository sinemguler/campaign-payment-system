package com.example.campaignpaymentsystem.mapper;

import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import org.springframework.stereotype.Component;

@Component
public class CampaignMapper {

    public CampaignResponse toResponse(Campaign campaign){
        CampaignResponse campaignResponse = new CampaignResponse();
        campaignResponse.setId(campaign.getId());
        campaignResponse.setName(campaign.getName());
        campaignResponse.setDescription(campaign.getDescription());
        campaignResponse.setStartDate(campaign.getStartDate());
        campaignResponse.setEndDate(campaign.getEndDate());
        campaignResponse.setMinAge(campaign.getMinAge());
        campaignResponse.setMaxAge(campaign.getMaxAge());
        campaignResponse.setCampaignStatus(campaign.getCampaignStatus());
        campaignResponse.setCreatedAt(campaign.getCreatedAt());
        campaignResponse.setUpdatedAt(campaign.getUpdatedAt());

        return campaignResponse;
    }

}
