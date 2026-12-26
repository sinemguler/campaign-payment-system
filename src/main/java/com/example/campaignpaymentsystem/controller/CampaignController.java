package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.service.CampaignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor
public class CampaignController {

    private final CampaignService campaignService;

    @PostMapping
    public ResponseEntity<CampaignResponse> createCampaign(@Valid @RequestBody CampaignRequest campaignRequest){
        CampaignResponse campaignResponse =  campaignService.createCampaign(campaignRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(campaignResponse);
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
    public ResponseEntity<Void> deleteCampaign(@PathVariable Long id){
        campaignService.deleteCampaign(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public List<CampaignResponse> getAllCampaigns(){
        return campaignService.getAllCampaigns();
    }

}
