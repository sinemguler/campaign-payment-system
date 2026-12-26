package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CustomerCampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.service.CustomerCampaignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer-campaigns")
@RequiredArgsConstructor
public class CustomerCampaignController {

    private final CustomerCampaignService customerCampaignService;

    @PostMapping
    public ResponseEntity<CustomerCampaignResponse> joinCampaign(@Valid @RequestBody CustomerCampaignRequest customerCampaignRequest){
        CustomerCampaignResponse customerCampaignResponse =  customerCampaignService.joinCampaign(customerCampaignRequest);
    return ResponseEntity.status(HttpStatus.CREATED).body(customerCampaignResponse);
    }

    @GetMapping("/{id}")
    public CustomerCampaignResponse getCustomerCampaign(@PathVariable Long id){
        return customerCampaignService.getCustomerCampaign(id);
    }

    @GetMapping
    public List<CustomerCampaignResponse> getAllCustomerCampaigns(){
        return customerCampaignService.getAllCustomerCampaigns();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCustomerCampaign(@PathVariable Long id){
        customerCampaignService.deleteCustomerCampaign(id);
        return ResponseEntity.noContent().build();
    }
}
