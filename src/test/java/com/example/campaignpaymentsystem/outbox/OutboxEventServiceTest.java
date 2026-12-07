package com.example.campaignpaymentsystem.outbox;


import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OutboxEventServiceTest {
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private ObjectMapper objectMapper;
    @InjectMocks
    private OutboxEventService outboxEventService;


    @Test
    void saveEvent_shouldSaveOutboxEventSuccessfully() {
        String aggregateType = "PAYMENT";
        String eventType = "PAYMENT_CREATED";
        String topic = "payment-created-topic";
        String messageKey = "1";
        PaymentCreatedEvent event = new PaymentCreatedEvent();

        String payload = "{\"paymentId\":1}";

        tools.jackson.databind.node.ObjectNode mockNode = new tools.jackson.databind.json.JsonMapper().createObjectNode().put("paymentId", 1);
        when(objectMapper.valueToTree(event))
                .thenReturn(mockNode);

        outboxEventService.saveEvent(
                aggregateType,
                eventType,
                topic,
                messageKey,
                event
        );

        ArgumentCaptor<OutboxEvent> captor =
                ArgumentCaptor.forClass(OutboxEvent.class);

        verify(outboxEventRepository).save(captor.capture());

        OutboxEvent savedEvent = captor.getValue();

        assertEquals(aggregateType, savedEvent.getAggregateType());
        assertEquals(eventType, savedEvent.getEventType());
        assertEquals(topic, savedEvent.getTopic());
        assertEquals(messageKey, savedEvent.getMessageKey());
        assertEquals(payload, savedEvent.getPayload());
        assertEquals(OutboxStatus.PENDING, savedEvent.getStatus());
        assertEquals(0, savedEvent.getRetryCount());
        assertNotNull(savedEvent.getCreatedAt());
    }

    @Test
    void markAsPublished_shouldUpdateOutboxEventSuccessfully() {
        Long eventId = 1L;

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setId(eventId);
        outboxEvent.setStatus(OutboxStatus.PENDING);

        when(outboxEventRepository.findById(eventId))
                .thenReturn(Optional.of(outboxEvent));

        outboxEventService.markAsPublished(eventId);

        assertEquals(OutboxStatus.PUBLISHED, outboxEvent.getStatus());
        assertNotNull(outboxEvent.getPublishedAt());

        verify(outboxEventRepository).findById(eventId);
    }

    @Test
    void markAsFailed_shouldUpdateOutboxEventSuccessfully() {
        Long eventId = 1L;
        String errorMessage = "Kafka connection failed";

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setId(eventId);
        outboxEvent.setStatus(OutboxStatus.PENDING);

        when(outboxEventRepository.findById(eventId))
                .thenReturn(Optional.of(outboxEvent));

        outboxEventService.markAsFailed(eventId, errorMessage);

        assertEquals(OutboxStatus.FAILED, outboxEvent.getStatus());
        assertEquals(errorMessage, outboxEvent.getLastError());

        verify(outboxEventRepository).findById(eventId);
    }


    @Test
    void incrementRetryCount_shouldUpdateRetryCountSuccessfully() {
        Long eventId = 1L;
        int newRetryCount = 2;

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setId(eventId);
        outboxEvent.setRetryCount(1);

        when(outboxEventRepository.findById(eventId))
                .thenReturn(Optional.of(outboxEvent));

        outboxEventService.incrementRetryCount(eventId, newRetryCount);

        assertEquals(newRetryCount, outboxEvent.getRetryCount());

        verify(outboxEventRepository).findById(eventId);
    }
}
