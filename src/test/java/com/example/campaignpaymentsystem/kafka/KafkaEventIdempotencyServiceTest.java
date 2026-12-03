package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import com.example.campaignpaymentsystem.outbox.ProcessedEventService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;

@ExtendWith(MockitoExtension.class)
public class KafkaEventIdempotencyServiceTest {

    @Mock
    private ProcessedEventService processedEventService;

    @InjectMocks
    private KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @Test
    void shouldReturnTrueWhenIsProcessedForThisTime(){
        ConsumerRecord<String,Object> record = new ConsumerRecord<>("payment-created-topic", 0, 0L, "key", "value");
        record.headers().add("outbox-event-id", "123".getBytes(StandardCharsets.UTF_8));
        when(processedEventService.markAsProcessed(123L, "payment-group")).thenReturn(true);
        boolean result = kafkaEventIdempotencyService.isFirstProcessing(record, "payment-group");
        assertTrue(result);
        verify(processedEventService, times(1)).markAsProcessed(123L, "payment-group");
    }

    @Test
    void shouldReturnFalseWhenEventWasAlreadyProcessed() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>("payment-created-topic", 0, 0L, "key", "value");

        record.headers().add(
                "outbox-event-id",
                "123".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        when(processedEventService.markAsProcessed(123L, "payment-group"))
                .thenReturn(false);

        boolean result = kafkaEventIdempotencyService.isFirstProcessing(
                record, "payment-group"
        );

        assertFalse(result);

        verify(processedEventService, times(1))
                .markAsProcessed(123L, "payment-group");
    }

    @Test
    void shouldThrowExceptionWhenOutboxEventIdHeaderIsMissing() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>("payment-created-topic", 0, 0L, "key", "value");

        assertThrows(
                IllegalStateException.class,
                () -> kafkaEventIdempotencyService.isFirstProcessing(
                        record, "payment-group"
                )
        );

        verifyNoInteractions(processedEventService);
    }

}
