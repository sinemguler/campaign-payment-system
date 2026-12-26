package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerCacheServiceTest {
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @InjectMocks
    private CustomerCacheService customerCacheService;

    @Test
    void shouldReturnNullWhenCacheExceptionOccurs() {
        Long CustomerId = 1L;
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis connection error"));

        CustomerResponse actualResponse = customerCacheService.getFromCache(CustomerId);

        assertNull(actualResponse);
    }

    @Test
    void getFromCache_shouldReturnCustomerWhenCacheExists() {
        Long id = 1L;
        String key = "customer:1";
        String cachedData = "{\"id\":1,\"name\":\"Test Customer\"}";

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(id);
        expectedResponse.setName("Test Customer");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(key)).thenReturn(cachedData);
        when(objectMapper.readValue(cachedData, CustomerResponse.class))
                .thenReturn(expectedResponse);

        CustomerResponse result = customerCacheService.getFromCache(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Test Customer", result.getName());

        verify(valueOperations).get(key);
        verify(objectMapper).readValue(cachedData, CustomerResponse.class);
    }

    @Test
    void getFromCache_shouldReturnNullWhenCacheDoesNotExist() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("customer:1")).thenReturn(null);

        CustomerResponse result = customerCacheService.getFromCache(1L);

        assertNull(result);

        verify(valueOperations).get("customer:1");
        verifyNoInteractions(objectMapper);
    }

    @Test
    void getFromCache_shouldReturnNullWhenRedisThrowsException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("customer:1"))
                .thenThrow(new RuntimeException("Redis unavailable"));

        CustomerResponse result = customerCacheService.getFromCache(1L);

        assertNull(result);
    }

    @Test
    void saveToCache_shouldSaveCustomerWithCorrectKeyAndTtl() {
        Long id = 1L;
        String key = "customer:1";
        String json = "{\"id\":1,\"name\":\"Test Customer\"}";

        CustomerResponse response = new CustomerResponse();
        response.setId(id);
        response.setName("Test Customer");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(objectMapper.writeValueAsString(response)).thenReturn(json);

        customerCacheService.saveToCache(id, response);

        verify(objectMapper).writeValueAsString(response);
        verify(valueOperations).set(key, json, Duration.ofMinutes(10));
    }

    @Test
    void saveToCache_shouldNotThrowExceptionWhenSerializationFails() {
        CustomerResponse response = new CustomerResponse();

        when(objectMapper.writeValueAsString(response))
                .thenThrow(new RuntimeException("Serialization failed"));

        assertDoesNotThrow(() ->
                customerCacheService.saveToCache(1L, response));

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void evictCache_shouldDeleteCustomerCache() {
        customerCacheService.evictCache(1L);

        verify(redisTemplate).delete("customer:1");
    }

    @Test
    void evictCache_shouldNotThrowExceptionWhenRedisFails() {
        when(redisTemplate.delete("customer:1"))
                .thenThrow(new RuntimeException("Redis unavailable"));

        assertDoesNotThrow(() ->
                customerCacheService.evictCache(1L));

        verify(redisTemplate).delete("customer:1");
    }

    @Test
    void evictCacheAfterCommit_shouldEvictCacheImmediatelyWhenTransactionIsNotActive() {
        Long id = 1L;

        customerCacheService.evictCacheAfterCommit(id);

        verify(redisTemplate).delete("customer:1");
    }

    @Test
    void evictCacheAfterCommit_shouldEvictCacheAfterTransactionCommit() {
        Long id = 1L;

        TransactionSynchronizationManager.initSynchronization();

        try {
            customerCacheService.evictCacheAfterCommit(id);

            verify(redisTemplate, never()).delete("customer:1");

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            verify(redisTemplate).delete("customer:1");

        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
