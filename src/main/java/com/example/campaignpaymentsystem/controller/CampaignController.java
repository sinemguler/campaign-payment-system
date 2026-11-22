package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.service.CampaignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor
public class CampaignController {

    private final CampaignService campaignService;

    @PostMapping
    public CampaignResponse createCampaign(@Valid @RequestBody CampaignRequest campaignRequest){
        return campaignService.createCampaign(campaignRequest);
    }

    @GetMapping("/{id}")
    public CampaignResponse getCampaign(@PathVariable Long id){
        return campaignService.getCampaign(id);
    }

    @PutMapping("/{id}")
    public CampaignResponse updateCampaign(@PathVariable Long id, @Valid @RequestBody CampaignRequest campaignRequest){
        return campaignService.updateCampaign(id,campaignRequest);
    }

    @DeleteMapping("/{id}")
    public void deleteCampaign(@PathVariable Long id){
        campaignService.deleteCampaign(id);
    }

    @GetMapping
    public List<CampaignResponse> getAllCampaigns(){
        return campaignService.getAllCampaigns();
    }

}
