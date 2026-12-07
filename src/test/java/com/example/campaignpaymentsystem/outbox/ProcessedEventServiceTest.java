
package com.example.campaignpaymentsystem.outbox;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcessedEventServiceTest {

    @Mock
    private ProcessedEventRepository processedEventRepository;

    @InjectMocks
    private ProcessedEventService processedEventService;


    @Test
    void markAsProcessed_shouldReturnTrueWhenEventIsInserted() {
        Long eventId = 1L;
        String consumerName = "payment-consumer";

        when(processedEventRepository.insertIfNotExists(
                eq(eventId),
                eq(consumerName),
                any(LocalDateTime.class)
        )).thenReturn(1);

        boolean result = processedEventService.markAsProcessed(
                eventId,
                consumerName
        );

        assertTrue(result);

        verify(processedEventRepository).insertIfNotExists(
                eq(eventId),
                eq(consumerName),
                any(LocalDateTime.class)
        );
    }


    @Test
    void markAsProcessed_shouldReturnFalseWhenEventAlreadyExists() {
        Long eventId = 1L;
        String consumerName = "payment-consumer";

        when(processedEventRepository.insertIfNotExists(
                eq(eventId),
                eq(consumerName),
                any(LocalDateTime.class)
        )).thenReturn(0);

        boolean result = processedEventService.markAsProcessed(
                eventId,
                consumerName
        );

        assertFalse(result);

        verify(processedEventRepository).insertIfNotExists(
                eq(eventId),
                eq(consumerName),
                any(LocalDateTime.class)
        );
    }
}
