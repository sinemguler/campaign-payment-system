package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CustomerEventConsumer {

    @KafkaListener(topics = KafkaTopics.CUSTOMER_CREATED, groupId = KafkaConsumerGroups.CUSTOMER_GROUP)
    public void consume(CustomerCreatedEvent event){
        log.info("Customer created event received. Customer ID: {}, Name: {}, Email: {}",
                event.getCustomerId(),
                event.getName(),
                event.getEmail());
    }
}
