package com.example.campaignpaymentsystem.kafka.consumer;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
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
public class PaymentEventConsumer {
    private final KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @KafkaListener(topics = KafkaTopics.PAYMENT_CREATED, groupId = KafkaConsumerGroups.PAYMENT_GROUP)
    @Transactional
    public void consumePaymentEvent(ConsumerRecord<String, PaymentCreatedEvent> record){

        PaymentCreatedEvent event = record.value();

        boolean firstProcessing = kafkaEventIdempotencyService.isFirstProcessing(record, KafkaConsumerGroups.PAYMENT_GROUP);

        if(!firstProcessing){
            log.info("Duplicate payment event ignored");
            return;
        }

        log.info(
                "Payment event received successfully. " +
                        "Payment ID: {}, Customer ID: {}, Amount: {}, Status: {}, Payment Date: {}",
                event.getPaymentId(),
                event.getCustomerId(),
                event.getAmount(),
                event.getPaymentStatus(),
                event.getPaymentDate()
        );    }
}
