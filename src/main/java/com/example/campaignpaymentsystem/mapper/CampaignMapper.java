package com.example.campaignpaymentsystem.mapper;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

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

    public Campaign toEntity(CampaignRequest campaignRequest){
        Campaign campaign = new Campaign();
        campaign.setName(campaignRequest.getName());
        campaign.setDescription(campaignRequest.getDescription());
        campaign.setStartDate(campaignRequest.getStartDate());
        campaign.setEndDate(campaignRequest.getEndDate());
        campaign.setMinAge(campaignRequest.getMinAge());
        campaign.setMaxAge(campaignRequest.getMaxAge());
        return campaign;
    }

    public void updateEntity(CampaignRequest request, Campaign campaign) {
        campaign.setName(request.getName());
        campaign.setDescription(request.getDescription());
        campaign.setStartDate(request.getStartDate());
        campaign.setEndDate(request.getEndDate());
        campaign.setMinAge(request.getMinAge());
        campaign.setMaxAge(request.getMaxAge());
    }

    public List<CampaignResponse> toResponseList(List<Campaign> campaigns){
        if(campaigns == null || campaigns.isEmpty()){
            return Collections.emptyList();
        }
        return campaigns.stream().map(this::toResponse).toList();
    }
}
