package com.example.campaignpaymentsystem.kafka.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(String topic, String key, Object event) {
        kafkaTemplate.send(topic, key, event).whenComplete((result, exception) -> {
            if (exception != null) {
                log.error("Failed to publish event to Kafka. Topic: {}, Key: {}",
                        topic,
                        key,
                        exception);
            } else {
                log.info(
                        "Event published to Kafka. Topic: {}, Key: {}",
                        topic,
                        key
                );
            }
        });
    }

}
