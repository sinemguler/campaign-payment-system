package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CampaignEventConsumer {

    @KafkaListener(topics = KafkaTopics.CAMPAIGN_CREATED, groupId = KafkaConsumerGroups.CAMPAIGN_GROUP)
    public void consume(CampaignCreatedEvent event){
        log.info(
                "Campaign created event received. Campaign ID: {}, Name: {}",
                event.getCampaignId(),
                event.getName()
        );
    }
}
