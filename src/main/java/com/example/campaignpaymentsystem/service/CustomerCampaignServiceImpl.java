package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerCampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import com.example.campaignpaymentsystem.exception.CampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.CustomerCampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.InvalidCustomerCampaignException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.mapper.CustomerCampaignMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CampaignRepository;
import com.example.campaignpaymentsystem.repository.CustomerCampaignRepository;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerCampaignServiceImpl implements CustomerCampaignService{

    private final CustomerCampaignRepository customerCampaignRepository;
    private final CustomerRepository customerRepository;
    private final CampaignRepository campaignRepository;
    private final CustomerCampaignMapper customerCampaignMapper;
    private final OutboxEventService outboxEventService;

    @Override
    public CustomerCampaignResponse joinCampaign(CustomerCampaignRequest customerCampaignRequest) {
        Optional<Customer> customerOptional = customerRepository.findById(customerCampaignRequest.getCustomerId());
        Optional<Campaign> campaignOptional = campaignRepository.findById(customerCampaignRequest.getCampaignId());

        if(customerOptional.isEmpty()){
            throw new CustomerNotFoundException("Customer not found");
        }

        if(campaignOptional.isEmpty()){
            throw new CampaignNotFoundException("Campaign not found");
        }

        Customer customer = customerOptional.get();
        Campaign campaign = campaignOptional.get();

        if(campaign.getCampaignStatus() != CampaignStatus.ACTIVE){
            throw new InvalidCustomerCampaignException("Campaign is not active");
        }

        LocalDate today = LocalDate.now();

        if(today.isBefore(campaign.getStartDate()) || today.isAfter(campaign.getEndDate())){
            throw new InvalidCustomerCampaignException("Campaign is not available for participation");
        }

        int customerAge = Period.between(customer.getBirthDate(), LocalDate.now()).getYears();

        if(campaign.getMinAge() != null && customerAge < campaign.getMinAge()){
            throw new InvalidCustomerCampaignException("Customer does not meet the minimum age requirement");
        }

        if(campaign.getMaxAge() != null && customerAge > campaign.getMaxAge()){
            throw new InvalidCustomerCampaignException("Customer does not meet the maximum age requirement");
        }

        boolean alreadyJoined = customerCampaignRepository.existsByCustomerIdAndCampaignId(customer.getId(), campaign.getId());
        if(alreadyJoined){
            throw new InvalidCustomerCampaignException("Customer already joined this campaign");
        }

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setCustomer(customer);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setJoinedAt(LocalDateTime.now());
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);

        CustomerCampaign savedCustomerCampaign = customerCampaignRepository.save(customerCampaign);

        CustomerJoinedCampaignEvent customerJoinedCampaignEvent = CustomerJoinedCampaignEvent.builder()
                .customerCampaignId(savedCustomerCampaign.getId())
                .customerId(customer.getId())
                .campaignId(campaign.getId())
                .joinedAt(savedCustomerCampaign.getJoinedAt()).build();

        outboxEventService.saveEvent("CUSTOMER_CAMPAIGN", "CUSTOMER_CAMPAIGN_CREATED", KafkaTopics.CUSTOMER_JOINED_CAMPAIGN, savedCustomerCampaign.getId().toString(), customerJoinedCampaignEvent);

        return customerCampaignMapper.toResponse(savedCustomerCampaign);

    }

    @Override
    public CustomerCampaignResponse getCustomerCampaign(Long id) {
        Optional<CustomerCampaign> customerCampaignOptional = customerCampaignRepository.findById(id);

        if(customerCampaignOptional.isEmpty()){
            throw new CustomerCampaignNotFoundException("Customer campaign not found");
        }

        CustomerCampaign customerCampaign = customerCampaignOptional.get();
        return customerCampaignMapper.toResponse(customerCampaign);
    }

    @Override
    public List<CustomerCampaignResponse> getAllCustomerCampaigns() {
        List<CustomerCampaign> customerCampaigns = customerCampaignRepository.findAll();
        List<CustomerCampaignResponse> customerCampaignResponses = new ArrayList<>();

        for(CustomerCampaign customerCampaign : customerCampaigns){
            customerCampaignResponses.add(customerCampaignMapper.toResponse(customerCampaign));
        }
        return customerCampaignResponses;
    }

    @Override
    public void deleteCustomerCampaign(Long id) {
        Optional<CustomerCampaign> customerCampaignOptional = customerCampaignRepository.findById(id);

        if(customerCampaignOptional.isEmpty()){
            throw new CustomerCampaignNotFoundException("Customer campaign not found");
        }

        customerCampaignRepository.deleteById(id);
    }
}
