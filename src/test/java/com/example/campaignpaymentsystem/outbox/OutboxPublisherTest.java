
package com.example.campaignpaymentsystem.outbox;

import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxEventService outboxEventService;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private OutboxPublisher outboxPublisher;


    @Test
    void publishPendingEvents_shouldPublishEventSuccessfully() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        CompletableFuture<SendResult<String, Object>> future =
                CompletableFuture.completedFuture(null);

        when(kafkaTemplate.send(
                ArgumentMatchers.<ProducerRecord<String, Object>>any()
        )).thenReturn(future);

        outboxPublisher.publishPendingEvents();

        ArgumentCaptor<ProducerRecord<String, Object>> captor =
                ArgumentCaptor.captor();

        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, Object> sentRecord = captor.getValue();

        assertEquals("payment-created-topic", sentRecord.topic());
        assertEquals("1", sentRecord.key());
        assertEquals(event, sentRecord.value());

        Header header = sentRecord.headers().lastHeader("outbox-event-id");

        assertNotNull(header);
        assertEquals(
                eventId.toString(),
                new String(header.value(), StandardCharsets.UTF_8)
        );

        verify(outboxEventService).markAsPublished(eq(eventId), anyString());

        verify(outboxEventService, never()).handlePublishFailure(
                anyLong(),
                anyString(),
                anyString()
        );
    }


    @Test
    void publishPendingEvents_shouldIncrementRetryCountWhenKafkaFails() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        CompletableFuture<SendResult<String, Object>> failedFuture =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka connection failed")
                );

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(failedFuture);

        outboxPublisher.publishPendingEvents();

        verify(outboxEventService).handlePublishFailure(
                eq(eventId),
                anyString(),
                contains("Kafka connection failed")
        );

        verify(outboxEventService, never())
                .markAsPublished(anyLong(), anyString());
    }


    @Test
    void publishPendingEvents_shouldMarkAsFailedWhenMaxRetriesReached() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                2
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        CompletableFuture<SendResult<String, Object>> failedFuture =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka connection failed")
                );

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(failedFuture);

        outboxPublisher.publishPendingEvents();

        verify(outboxEventService).handlePublishFailure(
                eq(eventId),
                anyString(),
                contains("Kafka connection failed")
        );

        verify(outboxEventService, never())
                .markAsPublished(anyLong(), anyString());
    }


    @Test
    void publishPendingEvents_shouldIncrementRetryCountWhenEventTypeIsUnknown() {
        Long eventId = 1L;

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "UNKNOWN_EVENT",
                "{}",
                0
        );

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        outboxPublisher.publishPendingEvents();


        verify(outboxEventService).handlePublishFailure(
                eq(eventId),
                anyString(),
                contains("Unknown event type")
        );
        verify(outboxEventService, never())
                .markAsPublished(anyLong(), anyString());
    }


    @Test
    void publishPendingEvents_shouldTreatNullRetryCountAsZero() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                null
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        CompletableFuture<SendResult<String, Object>> failedFuture =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka connection failed")
                );

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(failedFuture);

        outboxPublisher.publishPendingEvents();

        verify(outboxEventService).handlePublishFailure(
                eq(eventId),
                anyString(),
                contains("Kafka connection failed")
        );
    }


    @Test
    void publishPendingEvents_shouldStopWhenInterrupted() {
        Long firstEventId = 1L;
        Long secondEventId = 2L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent firstEvent = createOutboxEvent(
                firstEventId,
                "PAYMENT_CREATED",
                payload,
                0
        );

        OutboxEvent secondEvent = createOutboxEvent(
                secondEventId,
                "PAYMENT_CREATED",
                payload,
                0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(firstEvent, secondEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        CompletableFuture<SendResult<String, Object>> interruptedFuture =
                new CompletableFuture<>() {
                    @Override
                    public SendResult<String, Object> get()
                            throws InterruptedException {
                        throw new InterruptedException("Thread interrupted");
                    }
                };

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(interruptedFuture);

        outboxPublisher.publishPendingEvents();

        assertTrue(Thread.currentThread().isInterrupted());

        verify(kafkaTemplate, times(1))
                .send(ArgumentMatchers.<ProducerRecord<String, Object>>any());

        verify(outboxEventService, never())
                .markAsPublished(anyLong(), anyString());
        verify(outboxEventService, never())
                .handlePublishFailure(anyLong(), anyString(), anyString());

        boolean interruptStatus = Thread.interrupted();
        assertTrue(interruptStatus);
    }

    @Test
    void publishPendingEvents_shouldLogSuccessWhenEventIsMarkedAsPublished() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId, "PAYMENT_CREATED", payload, 0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        when(outboxEventService.markAsPublished(eq(eventId), anyString()))
                .thenReturn(true);

        outboxPublisher.publishPendingEvents();
        verify(outboxEventService).markAsPublished(eq(eventId), anyString());
    }

    @Test
    void publishPendingEvents_shouldLogErrorWhenFailureIsHandled() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId, "PAYMENT_CREATED", payload, 0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(CompletableFuture.failedFuture(
                        new RuntimeException("Kafka connection failed")
                ));

        when(outboxEventService.handlePublishFailure(
                eq(eventId), anyString(), contains("Kafka connection failed")
        )).thenReturn(true);

        outboxPublisher.publishPendingEvents();

        verify(outboxEventService).handlePublishFailure(
                eq(eventId), anyString(), contains("Kafka connection failed")
        );
    }

    @Test
    void publishPendingEvents_shouldUseExceptionClassNameWhenErrorMessageIsNull() throws Exception {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId, "PAYMENT_CREATED", payload, 0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(outboxEvent));

        when(objectMapper.readValue(payload, PaymentCreatedEvent.class))
                .thenReturn(event);

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(future);

        when(future.get())
                .thenThrow(new ExecutionException(null, null));

        when(outboxEventService.handlePublishFailure(
                eq(eventId), anyString(), eq("ExecutionException")
        )).thenReturn(true);

        outboxPublisher.publishPendingEvents();
    }

    @Test
    void publishPendingEvents_shouldResolveAllSupportedEventTypes(){
        String customerPayload = "{\"customerId\":1}";
        String campaignPayload = "{\"campaignId\":1}";
        String customerCampaignPayload = "{\"customerId\":1}";

        OutboxEvent customerEvent = createOutboxEvent(
                2L, "CUSTOMER_CREATED", customerPayload, 0
        );

        OutboxEvent campaignEvent = createOutboxEvent(
                3L, "CAMPAIGN_CREATED", campaignPayload, 0
        );

        OutboxEvent customerCampaignEvent = createOutboxEvent(
                4L, "CUSTOMER_JOINED_CAMPAIGN", customerCampaignPayload, 0
        );

        CustomerCreatedEvent customerCreatedEvent = new CustomerCreatedEvent();
        CampaignCreatedEvent campaignCreatedEvent = new CampaignCreatedEvent();
        CustomerJoinedCampaignEvent joinedCampaignEvent =
                new CustomerJoinedCampaignEvent();

        when(outboxEventService.claimEvents(anyString(), eq(10), eq(120L)))
                .thenReturn(List.of(
                        customerEvent,
                        campaignEvent,
                        customerCampaignEvent
                ));

        when(objectMapper.readValue(customerPayload, CustomerCreatedEvent.class))
                .thenReturn(customerCreatedEvent);

        when(objectMapper.readValue(campaignPayload, CampaignCreatedEvent.class))
                .thenReturn(campaignCreatedEvent);

        when(objectMapper.readValue(
                customerCampaignPayload, CustomerJoinedCampaignEvent.class
        )).thenReturn(joinedCampaignEvent);

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        outboxPublisher.publishPendingEvents();

        verify(objectMapper).readValue(customerPayload, CustomerCreatedEvent.class);
        verify(objectMapper).readValue(campaignPayload, CampaignCreatedEvent.class);
        verify(objectMapper).readValue(
                customerCampaignPayload, CustomerJoinedCampaignEvent.class
        );

        verify(kafkaTemplate, times(3))
                .send(ArgumentMatchers.<ProducerRecord<String, Object>>any());
    }



    private OutboxEvent createOutboxEvent(
            Long id,
            String eventType,
            String payload,
            Integer retryCount
    ) {
        OutboxEvent outboxEvent = new OutboxEvent();

        outboxEvent.setId(id);
        outboxEvent.setAggregateType("PAYMENT");
        outboxEvent.setEventType(eventType);
        outboxEvent.setTopic("payment-created-topic");
        outboxEvent.setMessageKey(id.toString());
        outboxEvent.setPayload(payload);
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setRetryCount(retryCount);

        return outboxEvent;
    }
}
