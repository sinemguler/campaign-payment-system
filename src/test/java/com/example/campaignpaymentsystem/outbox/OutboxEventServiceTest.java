package com.example.campaignpaymentsystem.outbox;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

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
    void claimEvents_shouldClaimEventsSuccessfully() {
        String instanceId = "instance-1";
        int batchSize = 10;
        long leaseSeconds = 120;

        OutboxEvent event = new OutboxEvent();
        event.setStatus(OutboxStatus.PENDING);

        when(outboxEventRepository.findEventsToClaim(
                any(LocalDateTime.class),
                eq(batchSize)
        )).thenReturn(List.of(event));

        List<OutboxEvent> claimedEvents =
                outboxEventService.claimEvents(
                        instanceId,
                        batchSize,
                        leaseSeconds
                );

        assertEquals(1, claimedEvents.size());
        assertEquals(OutboxStatus.PROCESSING, event.getStatus());
        assertEquals(instanceId, event.getClaimedBy());
        assertNotNull(event.getLockedUntil());

        verify(outboxEventRepository).findEventsToClaim(
                any(LocalDateTime.class),
                eq(batchSize)
        );
    }

    @Test
    void markAsPublished_shouldReturnTrueWhenEventIsOwned() {
        Long eventId = 1L;
        String instanceId = "instance-1";

        when(outboxEventRepository.markAsPublishedIfOwned(
                eq(eventId),
                eq(instanceId),
                any(LocalDateTime.class)
        )).thenReturn(1);

        boolean result =
                outboxEventService.markAsPublished(eventId, instanceId);

        assertTrue(result);

        verify(outboxEventRepository).markAsPublishedIfOwned(
                eq(eventId),
                eq(instanceId),
                any(LocalDateTime.class)
        );
    }

    @Test
    void markAsPublished_shouldReturnFalseWhenEventIsNotOwned() {
        Long eventId = 1L;
        String instanceId = "instance-1";

        when(outboxEventRepository.markAsPublishedIfOwned(
                eq(eventId),
                eq(instanceId),
                any(LocalDateTime.class)
        )).thenReturn(0);

        boolean result =
                outboxEventService.markAsPublished(eventId, instanceId);

        assertFalse(result);
    }

    @Test
    void handlePublishFailure_shouldReturnTrueWhenEventIsOwned() {
        Long eventId = 1L;
        String instanceId = "instance-1";
        String errorMessage = "Kafka connection failed";

        when(outboxEventRepository.markAsFailedIfOwned(
                eventId,
                instanceId,
                errorMessage
        )).thenReturn(1);

        boolean result = outboxEventService.handlePublishFailure(
                eventId,
                instanceId,
                errorMessage
        );

        assertTrue(result);

        verify(outboxEventRepository).markAsFailedIfOwned(
                eventId,
                instanceId,
                errorMessage
        );
    }

    @Test
    void handlePublishFailure_shouldReturnFalseWhenEventIsNotOwned() {
        Long eventId = 1L;
        String instanceId = "instance-1";
        String errorMessage = "Kafka connection failed";

        when(outboxEventRepository.markAsFailedIfOwned(
                eventId,
                instanceId,
                errorMessage
        )).thenReturn(0);

        boolean result = outboxEventService.handlePublishFailure(
                eventId,
                instanceId,
                errorMessage
        );

        assertFalse(result);
    }
}
