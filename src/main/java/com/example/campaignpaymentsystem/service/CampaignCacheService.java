package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class CampaignCacheService {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "campaign:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    public CampaignResponse getFromCache(Long id){
        String key = buildCacheKey(id);
        try {
            String cachedData = redisTemplate.opsForValue().get(key);
            if (cachedData != null) {
                return objectMapper.readValue(cachedData, CampaignResponse.class);
            }
        } catch (Exception e) {
            log.warn("Redis cache read failed for campaign id: {}", id, e);
        }
        return null;
    }

    public void saveToCache(Long id, CampaignResponse campaignResponse){
        String key = buildCacheKey(id);
        try {
            String json = objectMapper.writeValueAsString(campaignResponse);
            redisTemplate.opsForValue().set(key, json, CACHE_TTL);
        } catch (Exception e) {
            log.warn("Redis cache write failed for campaign id: {}", id, e);
        }
    }

    public void evictCache(Long id){
        String key = buildCacheKey(id);
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Campaign cache eviction failed for campaign id: {}", id, e);
        }
    }

    private String buildCacheKey(Long id) {
        return CACHE_PREFIX + id;
    }

    public void evictCacheAfterCommit(Long id) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            evictCache(id);
                        }
                    }
            );
        } else {
            evictCache(id);
        }
    }
}
