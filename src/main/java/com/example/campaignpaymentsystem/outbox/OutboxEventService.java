package com.example.campaignpaymentsystem.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OutboxEventService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public void saveEvent(String aggregateType, String eventType, String topic, String messageKey, Object event){

            String payload = objectMapper.valueToTree(event).toString();

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateType(aggregateType)
                    .eventType(eventType).topic(topic).messageKey(messageKey).payload(payload)
                    .status(OutboxStatus.PENDING).createdAt(LocalDateTime.now()).build();

            outboxEventRepository.save(outboxEvent);
    }

    @Transactional
    public void markAsPublished(Long eventId){
        OutboxEvent outboxEvent = outboxEventRepository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Outbox event not found: " + eventId));

        outboxEvent.setStatus(OutboxStatus.PUBLISHED);
        outboxEvent.setPublishedAt(LocalDateTime.now());

        outboxEventRepository.save(outboxEvent);
    }

}
