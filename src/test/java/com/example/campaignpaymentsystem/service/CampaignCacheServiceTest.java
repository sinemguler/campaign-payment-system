package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CampaignCacheServiceTest {
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @InjectMocks
    private CampaignCacheService campaignCacheService;

    @Test
    void shouldReturnNullWhenCacheExceptionOccurs() {
        Long campaignId = 1L;
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis connection error"));

        CampaignResponse actualResponse = campaignCacheService.getFromCache(campaignId);

        assertNull(actualResponse);
    }

    @Test
    void getFromCache_shouldReturnCampaignWhenCacheExists() {
        Long id = 1L;
        String key = "campaign:1";
        String cachedData = "{\"id\":1,\"name\":\"Test Campaign\"}";

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(id);
        expectedResponse.setName("Test Campaign");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(key)).thenReturn(cachedData);
        when(objectMapper.readValue(cachedData, CampaignResponse.class))
                .thenReturn(expectedResponse);

        CampaignResponse result = campaignCacheService.getFromCache(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Test Campaign", result.getName());

        verify(valueOperations).get(key);
        verify(objectMapper).readValue(cachedData, CampaignResponse.class);
    }

    @Test
    void getFromCache_shouldReturnNullWhenCacheDoesNotExist() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("campaign:1")).thenReturn(null);

        CampaignResponse result = campaignCacheService.getFromCache(1L);

        assertNull(result);

        verify(valueOperations).get("campaign:1");
        verifyNoInteractions(objectMapper);
    }

    @Test
    void getFromCache_shouldReturnNullWhenRedisThrowsException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("campaign:1"))
                .thenThrow(new RuntimeException("Redis unavailable"));

        CampaignResponse result = campaignCacheService.getFromCache(1L);

        assertNull(result);
    }

    @Test
    void saveToCache_shouldSaveCampaignWithCorrectKeyAndTtl() {
        Long id = 1L;
        String key = "campaign:1";
        String json = "{\"id\":1,\"name\":\"Test Campaign\"}";

        CampaignResponse response = new CampaignResponse();
        response.setId(id);
        response.setName("Test Campaign");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(objectMapper.writeValueAsString(response)).thenReturn(json);

        campaignCacheService.saveToCache(id, response);

        verify(objectMapper).writeValueAsString(response);
        verify(valueOperations).set(key, json, Duration.ofMinutes(10));
    }

    @Test
    void saveToCache_shouldNotThrowExceptionWhenSerializationFails() {
        CampaignResponse response = new CampaignResponse();

        when(objectMapper.writeValueAsString(response))
                .thenThrow(new RuntimeException("Serialization failed"));

        assertDoesNotThrow(() ->
                campaignCacheService.saveToCache(1L, response));

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void evictCache_shouldDeleteCampaignCache() {
        campaignCacheService.evictCache(1L);

        verify(redisTemplate).delete("campaign:1");
    }

    @Test
    void evictCache_shouldNotThrowExceptionWhenRedisFails() {
        when(redisTemplate.delete("campaign:1"))
                .thenThrow(new RuntimeException("Redis unavailable"));

        assertDoesNotThrow(() ->
                campaignCacheService.evictCache(1L));

        verify(redisTemplate).delete("campaign:1");
    }

    @Test
    void evictCacheAfterCommit_shouldEvictCacheImmediatelyWhenTransactionIsNotActive() {
        Long id = 1L;

        campaignCacheService.evictCacheAfterCommit(id);

        verify(redisTemplate).delete("campaign:1");
    }

    @Test
    void evictCacheAfterCommit_shouldEvictCacheAfterTransactionCommit() {
        Long id = 1L;

        TransactionSynchronizationManager.initSynchronization();

        try {
            campaignCacheService.evictCacheAfterCommit(id);

            verify(redisTemplate, never()).delete("campaign:1");

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            verify(redisTemplate).delete("campaign:1");

        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
