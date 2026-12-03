package com.example.campaignpaymentsystem.kafka.consumer;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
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
public class CustomerCampaignEventConsumer {
    private final KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @KafkaListener(topics = KafkaTopics.CUSTOMER_JOINED_CAMPAIGN, groupId = KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP)
    @Transactional
    public void consume(ConsumerRecord<String, CustomerJoinedCampaignEvent> record) {

        CustomerJoinedCampaignEvent event = record.value();

        boolean firstProcessing = kafkaEventIdempotencyService.isFirstProcessing(record, KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP);

        if(!firstProcessing){
            log.info("Duplicate payment event ignored");
            return;
        }

        log.info(
                "Customer joined campaign event received. Customer Campaign ID: {}, Customer ID: {}, Campaign ID: {}",
                event.getCustomerCampaignId(),
                event.getCustomerId(),
                event.getCampaignId()
        );
    }


}
