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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignMapper campaignMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxEventService outboxEventService;

    private static final Logger log =
            LoggerFactory.getLogger(CampaignServiceImpl.class);

    @Override
    @Transactional
    public CampaignResponse createCampaign(CampaignRequest campaignRequest) {
        if (campaignRequest.getStartDate().isAfter(campaignRequest.getEndDate())) {
            throw new InvalidCampaignException("Start date cannot be after end date");
        }

        if (campaignRequest.getMinAge() != null && campaignRequest.getMaxAge() != null && campaignRequest.getMinAge() > campaignRequest.getMaxAge()) {
            throw new InvalidCampaignException("Minimum age cannot be greater than maximum age ");
        }

        Campaign campaign = new Campaign();

        campaign.setName(campaignRequest.getName());
        campaign.setDescription(campaignRequest.getDescription());
        campaign.setStartDate(campaignRequest.getStartDate());
        campaign.setEndDate(campaignRequest.getEndDate());
        campaign.setMinAge(campaignRequest.getMinAge());
        campaign.setMaxAge(campaignRequest.getMaxAge());
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setCreatedAt(LocalDateTime.now());
        campaign.setUpdatedAt(LocalDateTime.now());

        Campaign savedCampaign = campaignRepository.save(campaign);

        CampaignCreatedEvent campaignCreatedEvent = CampaignCreatedEvent.builder()
                .campaignId(savedCampaign.getId())
                .name(savedCampaign.getName())
                .startDate(savedCampaign.getStartDate())
                .endDate(savedCampaign.getEndDate()).build();

        outboxEventService.saveEvent("CAMPAIGN", "CAMPAIGN_CREATED", KafkaTopics.CAMPAIGN_CREATED, savedCampaign.getId().toString(), campaignCreatedEvent);

        return campaignMapper.toResponse(savedCampaign);
    }

    @Override
    public CampaignResponse getCampaign(Long id) {
        String key = "campaign:" + id;
        String cachedCampaign = null;

        try {
            cachedCampaign = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Redis cache could not be read for campaign id: {}", id, e);
        }

        if (cachedCampaign != null) {
            try {
                return objectMapper.readValue(cachedCampaign, CampaignResponse.class);
            } catch (Exception e) {
                log.warn("Cached campaign data could not be deserialized for campaign id: {}", id, e);
            }
        }

        Optional<Campaign> campaignOptional = campaignRepository.findById(id);

        if (campaignOptional.isEmpty()) {
            throw new CampaignNotFoundException("Campaign not found");
        }
        Campaign campaign = campaignOptional.get();
        CampaignResponse campaignResponse = campaignMapper.toResponse(campaign);

        try {
            String json = objectMapper.writeValueAsString(campaignResponse);
            redisTemplate.opsForValue().set(key, json, Duration.ofMinutes(10));
        } catch (Exception e) {
            log.warn("Campaign data could not be cached for campaign id: {}", id, e);
        }

        return campaignResponse;
    }

    @Override
    public CampaignResponse updateCampaign(Long id, CampaignRequest campaignRequest) {
        if (campaignRequest.getStartDate().isAfter(campaignRequest.getEndDate())) {
            throw new InvalidCampaignException("Start date cannot be after end date");
        }

        if (campaignRequest.getMinAge() != null && campaignRequest.getMaxAge() != null && campaignRequest.getMinAge() > campaignRequest.getMaxAge()) {
            throw new InvalidCampaignException("Minimum age cannot be greater than maximum age ");
        }

        Optional<Campaign> campaignOptional = campaignRepository.findById(id);

        if (campaignOptional.isEmpty()) {
            throw new CampaignNotFoundException("Campaign not found");
        }

        Campaign campaign = campaignOptional.get();

        campaign.setName(campaignRequest.getName());
        campaign.setDescription(campaignRequest.getDescription());
        campaign.setStartDate(campaignRequest.getStartDate());
        campaign.setEndDate(campaignRequest.getEndDate());
        campaign.setMinAge(campaignRequest.getMinAge());
        campaign.setMaxAge(campaignRequest.getMaxAge());

        campaign.setUpdatedAt(LocalDateTime.now());

        Campaign updatedCampaign = campaignRepository.save(campaign);

        try {
            redisTemplate.delete("campaign:" + id);
        }catch (Exception e){
            log.warn("Campaign cache could not be invalidated for campaign id: {}", id, e);
        }

        return campaignMapper.toResponse(updatedCampaign);
    }

    @Override
    public void deleteCampaign(Long id) {
        Optional<Campaign> campaignOptional = campaignRepository.findById(id);

        if (campaignOptional.isEmpty()) {
            throw new CampaignNotFoundException("Campaign not found");
        }

        campaignRepository.deleteById(id);

        try {
            redisTemplate.delete("campaign:" + id);
        } catch (Exception e) {
            log.warn("Campaign cache could not be invalidated for campaign id: {}", id, e);
        }
    }

    @Override
    public List<CampaignResponse> getAllCampaigns() {
        List<Campaign> campaigns = campaignRepository.findAll();
        List<CampaignResponse> campaignResponses = new ArrayList<>();

        for (Campaign campaign : campaigns) {
            campaignResponses.add(campaignMapper.toResponse(campaign));
        }
        return campaignResponses;
    }
}
