package com.example.campaignpaymentsystem.kafka.consumer;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignEventConsumer {

    private final KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @KafkaListener(topics = KafkaTopics.CAMPAIGN_CREATED, groupId = KafkaConsumerGroups.CAMPAIGN_GROUP)
    @Transactional
    public void consume(ConsumerRecord<String, CampaignCreatedEvent> record){

        CampaignCreatedEvent event = record.value();

        boolean firstProcessing = kafkaEventIdempotencyService.isFirstProcessing(record, KafkaConsumerGroups.CAMPAIGN_GROUP);

        if (!firstProcessing) {
            log.info("Duplicate campaign event ignored");
            return;
        }

        log.info(
                "Campaign created event received. Campaign ID: {}, Name: {}",
                event.getCampaignId(),
                event.getName()
        );
    }
}
