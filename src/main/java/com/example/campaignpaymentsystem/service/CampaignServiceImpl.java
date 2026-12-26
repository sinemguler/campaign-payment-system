package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.exception.CampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.InvalidCampaignException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.mapper.CampaignMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignMapper campaignMapper;
    private final OutboxEventService outboxEventService;
    private final CampaignCacheService campaignCacheService;

    @Override
    @Transactional
    public CampaignResponse createCampaign(CampaignRequest campaignRequest) {
        validateCampaignRequest(campaignRequest);

        Campaign campaign = campaignMapper.toEntity(campaignRequest);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setCreatedAt(LocalDateTime.now());
        campaign.setUpdatedAt(LocalDateTime.now());

        Campaign savedCampaign = campaignRepository.save(campaign);

        saveCampaignCreatedEventToOutbox(savedCampaign);

        return campaignMapper.toResponse(savedCampaign);
    }

    @Override
    public CampaignResponse getCampaign(Long id) {
        CampaignResponse cached = campaignCacheService.getFromCache(id);
        if(cached != null){
            return cached;
        }

        Campaign campaign = findCampaignByIdOrThrow(id);
        CampaignResponse campaignResponse = campaignMapper.toResponse(campaign);

        campaignCacheService.saveToCache(id, campaignResponse);

        return campaignResponse;
    }

    @Override
    @Transactional
    public CampaignResponse updateCampaign(Long id, CampaignRequest campaignRequest) {
        validateCampaignRequest(campaignRequest);

        Campaign campaign = findCampaignByIdOrThrow(id);

        campaignMapper.updateEntity(campaignRequest, campaign);

        campaign.setUpdatedAt(LocalDateTime.now());

        Campaign updatedCampaign = campaignRepository.save(campaign);

        campaignCacheService.evictCacheAfterCommit(id);

        return campaignMapper.toResponse(updatedCampaign);
    }

    @Override
    @Transactional
    public void deleteCampaign(Long id) {
        findCampaignByIdOrThrow(id);

        campaignRepository.deleteById(id);

        campaignCacheService.evictCacheAfterCommit(id);
    }

    @Override
    public List<CampaignResponse> getAllCampaigns() {
        List<Campaign> campaigns = campaignRepository.findAll();
        return campaignMapper.toResponseList(campaigns);
    }

    private void validateCampaignRequest(CampaignRequest campaignRequest){
        if (campaignRequest.getStartDate().isAfter(campaignRequest.getEndDate())) {
            throw new InvalidCampaignException("Start date cannot be after end date");
        }

        if (campaignRequest.getMinAge() != null && campaignRequest.getMaxAge() != null && campaignRequest.getMinAge() > campaignRequest.getMaxAge()) {
            throw new InvalidCampaignException("Minimum age cannot be greater than maximum age ");
        }
    }

    private Campaign findCampaignByIdOrThrow(Long id){
        return campaignRepository.findById(id).orElseThrow(() -> new CampaignNotFoundException("Campaign not found"));
    }

    private void saveCampaignCreatedEventToOutbox(Campaign campaign){
        CampaignCreatedEvent campaignCreatedEvent = CampaignCreatedEvent.builder()
                .campaignId(campaign.getId())
                .name(campaign.getName())
                .startDate(campaign.getStartDate())
                .endDate(campaign.getEndDate()).build();

        outboxEventService.saveEvent("CAMPAIGN", "CAMPAIGN_CREATED", KafkaTopics.CAMPAIGN_CREATED, campaign.getId().toString(), campaignCreatedEvent);

    }
}
