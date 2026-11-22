package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;

import java.util.List;

public interface CampaignService {

    CampaignResponse createCampaign(CampaignRequest campaignRequest);

    CampaignResponse getCampaign(Long id);

    CampaignResponse updateCampaign(Long id, CampaignRequest campaignRequest);

    void deleteCampaign(Long id);

    List<CampaignResponse> getAllCampaigns();
}
