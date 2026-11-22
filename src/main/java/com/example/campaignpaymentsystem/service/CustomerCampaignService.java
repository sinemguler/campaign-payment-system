package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerCampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;

import java.util.List;

public interface CustomerCampaignService {

    CustomerCampaignResponse joinCampaign(CustomerCampaignRequest customerCampaignRequest);

    CustomerCampaignResponse getCustomerCampaign(Long id);

    List<CustomerCampaignResponse> getAllCustomerCampaigns();

    void deleteCustomerCampaign(Long id);
}
