
package com.example.campaignpaymentsystem.outbox;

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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private OutboxEventService outboxEventService;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private OutboxPublisher outboxPublisher;


    @Test
    void publishPendingEvents_shouldPublishEventSuccessfully(){
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                0
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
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

        verify(outboxEventService).markAsPublished(eventId);

        verify(outboxEventService, never())
                .incrementRetryCount(anyLong(), anyInt());

        verify(outboxEventService, never())
                .markAsFailed(anyLong(), anyString());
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

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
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

        verify(outboxEventService).incrementRetryCount(eventId, 1);

        verify(outboxEventService, never())
                .markAsPublished(eventId);

        verify(outboxEventService, never())
                .markAsFailed(anyLong(), anyString());
    }


    @Test
    void publishPendingEvents_shouldMarkAsFailedWhenMaxRetriesReached() {
        Long eventId = 1L;
        String payload = "{\"paymentId\":1}";

        OutboxEvent outboxEvent = createOutboxEvent(
                eventId,
                "PAYMENT_CREATED",
                payload,
                3
        );

        PaymentCreatedEvent event = new PaymentCreatedEvent();

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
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

        verify(outboxEventService).markAsFailed(
                eq(eventId),
                contains("Kafka connection failed")
        );

        verify(outboxEventService, never())
                .incrementRetryCount(anyLong(), anyInt());

        verify(outboxEventService, never())
                .markAsPublished(eventId);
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

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(outboxEvent));

        outboxPublisher.publishPendingEvents();

        verify(outboxEventService).incrementRetryCount(eventId, 1);

        verifyNoInteractions(objectMapper);
        verifyNoInteractions(kafkaTemplate);

        verify(outboxEventService, never())
                .markAsPublished(eventId);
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

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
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

        verify(outboxEventService).incrementRetryCount(eventId, 1);
    }


    @Test
    void publishPendingEvents_shouldStopWhenInterrupted()  {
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

        when(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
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
                .markAsPublished(anyLong());

        verify(outboxEventService, never())
                .incrementRetryCount(anyLong(), anyInt());

        verify(outboxEventService, never())
                .markAsFailed(anyLong(), anyString());

        boolean interruptStatus = Thread.interrupted();
        assertTrue(interruptStatus);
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
