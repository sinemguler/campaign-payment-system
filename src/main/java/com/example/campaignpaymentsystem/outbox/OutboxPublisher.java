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

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventService outboxEventService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        var pendingEvents = outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

        for (OutboxEvent outboxEvent : pendingEvents) {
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

                outboxEventService.markAsPublished(outboxEvent.getId());

                log.info(
                        "Outbox event published. Event ID: {}, Topic: {}",
                        outboxEvent.getId(),
                        outboxEvent.getTopic()
                );
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                log.error("Outbox publishing was interrupted.", exception);
                return;

            } catch (Exception exception) {
                log.error(
                        "Failed to publish outbox event. Event ID: {}",
                        outboxEvent.getId(),
                        exception
                );

                int currentRetry = outboxEvent.getRetryCount() == null ? 0 : outboxEvent.getRetryCount();
                if(currentRetry >= 3){
                    outboxEventService.markAsFailed(outboxEvent.getId(), exception.getMessage());
                    log.warn("Outbox event marked as FAILED due to max retries. Event ID: {}", outboxEvent.getId());
                }else {
                    outboxEventService.incrementRetryCount(outboxEvent.getId(), currentRetry + 1);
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