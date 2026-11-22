package com.example.campaignpaymentsystem.mapper;

import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import org.springframework.stereotype.Component;

@Component
public class CustomerCampaignMapper {
    
    public CustomerCampaignResponse toResponse(CustomerCampaign customerCampaign){
        CustomerCampaignResponse customerCampaignResponse = new CustomerCampaignResponse();
        customerCampaignResponse.setId(customerCampaign.getId());
        customerCampaignResponse.setCustomerId(customerCampaign.getCustomer().getId());
        customerCampaignResponse.setCampaignId(customerCampaign.getCampaign().getId());
        customerCampaignResponse.setJoinedAt(customerCampaign.getJoinedAt());
        customerCampaignResponse.setCustomerCampaignStatus(customerCampaign.getCustomerCampaignStatus());

        return customerCampaignResponse;
    }
}
