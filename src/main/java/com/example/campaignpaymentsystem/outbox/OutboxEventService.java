package com.example.campaignpaymentsystem.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OutboxEventService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void saveEvent(String aggregateType, String eventType, String topic, String messageKey, Object event) {

        String payload = objectMapper.valueToTree(event).toString();

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType(aggregateType)
                .eventType(eventType).topic(topic).messageKey(messageKey).payload(payload)
                .status(OutboxStatus.PENDING).createdAt(LocalDateTime.now()).build();

        outboxEventRepository.save(outboxEvent);
    }

    @Transactional
    public List<OutboxEvent> claimEvents(String instanceId, int batchSize, long leaseSeconds) {
        LocalDateTime now = LocalDateTime.now();
        List<OutboxEvent> events = outboxEventRepository.findEventsToClaim(now, batchSize);
        for (OutboxEvent event : events) {
            event.setStatus(OutboxStatus.PROCESSING);
            event.setClaimedBy(instanceId);
            event.setLockedUntil(now.plusSeconds(leaseSeconds));
        }
        return events;
    }

    @Transactional
    public boolean markAsPublished(Long id, String instanceId) {
        return outboxEventRepository.markAsPublishedIfOwned(
                id,
                instanceId,
                LocalDateTime.now()) == 1;
    }

    @Transactional
    public boolean handlePublishFailure(
            Long id,
            String instanceId,
            String errorMessage) {
        return outboxEventRepository.markAsFailedIfOwned(
                id,
                instanceId,
                errorMessage) == 1;
    }
}
