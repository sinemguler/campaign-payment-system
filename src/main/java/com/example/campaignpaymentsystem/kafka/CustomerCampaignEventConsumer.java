package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CustomerCampaignEventConsumer {

    @KafkaListener(topics = KafkaTopics.CUSTOMER_JOINED_CAMPAIGN, groupId = KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP)
    public void consume(CustomerJoinedCampaignEvent event) {
        log.info(
                "Customer joined campaign event received. Customer Campaign ID: {}, Customer ID: {}, Campaign ID: {}",
                event.getCustomerCampaignId(),
                event.getCustomerId(),
                event.getCampaignId()
        );
    }


}
