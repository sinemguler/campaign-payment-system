package com.example.campaignpaymentsystem.repository;

import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerCampaignRepository extends JpaRepository<CustomerCampaign, Long> {
    boolean existsByCustomerIdAndCampaignId(Long customerId, Long campaignId);
}
