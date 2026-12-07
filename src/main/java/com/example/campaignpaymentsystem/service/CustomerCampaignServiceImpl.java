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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;


@Service
@RequiredArgsConstructor
public class CustomerCampaignServiceImpl implements CustomerCampaignService{

    private final CustomerCampaignRepository customerCampaignRepository;
    private final CustomerRepository customerRepository;
    private final CampaignRepository campaignRepository;
    private final CustomerCampaignMapper customerCampaignMapper;
    private final OutboxEventService outboxEventService;

    @Override
    @Transactional
    public CustomerCampaignResponse joinCampaign(CustomerCampaignRequest customerCampaignRequest) {
        Customer customer = findCustomerOrThrow(customerCampaignRequest.getCustomerId());
        Campaign campaign = findCampaignOrThrow(customerCampaignRequest.getCampaignId());

        validateCampaignIsActive(campaign);

        LocalDate today = LocalDate.now();

        validateCampaignDates(campaign, today);

       validateCustomerAge(customer, campaign, today);

        validateCustomerHasNotJoined(customer, campaign);

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setCustomer(customer);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setJoinedAt(LocalDateTime.now());
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);

        CustomerCampaign savedCustomerCampaign = customerCampaignRepository.save(customerCampaign);

        saveCustomerCampaignCreatedEventToOutbox(savedCustomerCampaign, customer, campaign);
        return customerCampaignMapper.toResponse(savedCustomerCampaign);

    }

    @Override
    public CustomerCampaignResponse getCustomerCampaign(Long id) {
        CustomerCampaign customerCampaign = findCustomerCampaignOrThrow(id);

        return customerCampaignMapper.toResponse(customerCampaign);
    }

    @Override
    public List<CustomerCampaignResponse> getAllCustomerCampaigns() {
        List<CustomerCampaign> customerCampaigns = customerCampaignRepository.findAll();

        return customerCampaignMapper.toResponseList(customerCampaigns);
    }

    @Override
    public void deleteCustomerCampaign(Long id) {
        findCustomerCampaignOrThrow(id);

        customerCampaignRepository.deleteById(id);
    }

    private Customer findCustomerOrThrow(Long id){
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException("Customer not found"));
    }

    private Campaign findCampaignOrThrow(Long id){
        return campaignRepository.findById(id).orElseThrow(() -> new CampaignNotFoundException("Campaign not found"));
    }

    private CustomerCampaign findCustomerCampaignOrThrow(Long id){
        return customerCampaignRepository.findById(id).orElseThrow(() -> new CustomerCampaignNotFoundException("Customer campaign not found"));
    }

    private void validateCampaignIsActive(Campaign campaign){
        if(campaign.getCampaignStatus() != CampaignStatus.ACTIVE){
            throw new InvalidCustomerCampaignException("Campaign is not active");
        }
    }

    private void validateCampaignDates(Campaign campaign, LocalDate today){
        if(today.isBefore(campaign.getStartDate()) || today.isAfter(campaign.getEndDate())){
            throw new InvalidCustomerCampaignException("Campaign is not available for participation");
        }
    }

    private void validateCustomerAge(Customer customer, Campaign campaign, LocalDate today){
        int customerAge = Period.between(customer.getBirthDate(), today).getYears();

        if(campaign.getMinAge() != null && customerAge < campaign.getMinAge()){
            throw new InvalidCustomerCampaignException("Customer does not meet the minimum age requirement");
        }

        if(campaign.getMaxAge() != null && customerAge > campaign.getMaxAge()){
            throw new InvalidCustomerCampaignException("Customer does not meet the maximum age requirement");
        }
    }

    private void validateCustomerHasNotJoined(Customer customer, Campaign campaign){
        boolean alreadyJoined = customerCampaignRepository.existsByCustomerIdAndCampaignId(customer.getId(), campaign.getId());
        if(alreadyJoined){
            throw new InvalidCustomerCampaignException("Customer already joined this campaign");
        }
    }

    private void saveCustomerCampaignCreatedEventToOutbox(CustomerCampaign customerCampaign, Customer customer, Campaign campaign){
        CustomerJoinedCampaignEvent customerJoinedCampaignEvent = CustomerJoinedCampaignEvent.builder()
                .customerCampaignId(customerCampaign.getId())
                .customerId(customer.getId())
                .campaignId(campaign.getId())
                .joinedAt(customerCampaign.getJoinedAt()).build();

        outboxEventService.saveEvent("CUSTOMER_CAMPAIGN", "CUSTOMER_JOINED_CAMPAIGN", KafkaTopics.CUSTOMER_JOINED_CAMPAIGN, customerCampaign.getId().toString(), customerJoinedCampaignEvent);
    }
}
