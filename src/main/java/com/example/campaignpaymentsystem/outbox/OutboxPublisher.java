package com.example.campaignpaymentsystem.outbox;

import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final OutboxEventService outboxEventService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    private static final int BATCH_SIZE = 10;
    private static final long LEASE_SECONDS = 120;
    private final String instanceId = UUID.randomUUID().toString();

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        var claimedEvents = outboxEventService.claimEvents(instanceId, BATCH_SIZE, LEASE_SECONDS);

        for (OutboxEvent outboxEvent : claimedEvents) {
            try {
                Class<?> eventClass = resolveEventClass(
                        outboxEvent.getEventType()
                );

                Object event = objectMapper.readValue(
                        outboxEvent.getPayload(),
                        eventClass
                );

                ProducerRecord<String, Object> record = new ProducerRecord<>(outboxEvent.getTopic(), outboxEvent.getMessageKey(), event);

                record.headers().add("outbox-event-id", outboxEvent.getId().toString().getBytes(StandardCharsets.UTF_8));

                kafkaTemplate.send(record).get();

                boolean published = outboxEventService.markAsPublished(outboxEvent.getId(), instanceId);

                if (published) {
                    log.info("Outbox event published. id={}", outboxEvent.getId());
                } else {
                    log.warn("Outbox event could not be marked as published because ownership was lost. id={}", outboxEvent.getId());
                }

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                log.error("Outbox publishing was interrupted.", exception);
                return;

            } catch (Exception exception) {
                String errorMessage = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
                boolean handled = outboxEventService.handlePublishFailure(outboxEvent.getId(), instanceId, errorMessage);
                if (handled) {
                    log.error("Outbox event publishing failed. id={}", outboxEvent.getId(), exception);
                } else {
                    log.warn("Outbox event failure could not be recorded because ownership was lost. id={}", outboxEvent.getId());
                }
            }
        }

    }


    private Class<?> resolveEventClass(String eventType) {

        return switch (eventType) {
            case "PAYMENT_CREATED" -> PaymentCreatedEvent.class;
            case "CUSTOMER_CREATED" -> CustomerCreatedEvent.class;
            case "CAMPAIGN_CREATED" -> CampaignCreatedEvent.class;
            case "CUSTOMER_JOINED_CAMPAIGN" -> CustomerJoinedCampaignEvent.class;

            default -> throw new IllegalArgumentException(
                    "Unknown event type: " + eventType
            );
        };
    }
}

