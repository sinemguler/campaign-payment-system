package com.example.campaignpaymentsystem.kafka.consumer;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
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
public class CustomerEventConsumer {
    private final KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @KafkaListener(topics = KafkaTopics.CUSTOMER_CREATED, groupId = KafkaConsumerGroups.CUSTOMER_GROUP)
    @Transactional
    public void consume(ConsumerRecord<String, CustomerCreatedEvent> record){

        CustomerCreatedEvent event = record.value();

        boolean firstProcessing = kafkaEventIdempotencyService.isFirstProcessing(record, KafkaConsumerGroups.CUSTOMER_GROUP);

        if(!firstProcessing){
            log.info("Duplicate payment event ignored");
            return;
        }

        log.info("Customer created event received. Customer ID: {}, Name: {}, Email: {}",
                event.getCustomerId(),
                event.getName(),
                event.getEmail());
    }
}
