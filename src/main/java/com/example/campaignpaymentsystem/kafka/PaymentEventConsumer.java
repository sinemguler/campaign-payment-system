package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.outbox.ProcessedEventService;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentEventConsumer {
    private final ProcessedEventService processedEventService;

    @KafkaListener(topics = KafkaTopics.PAYMENT_CREATED, groupId = KafkaConsumerGroups.PAYMENT_GROUP)
    @Transactional
    public void consumePaymentEvent(ConsumerRecord<String, PaymentCreatedEvent> record){

        PaymentCreatedEvent event = record.value();

        var header = record.headers().lastHeader("outbox-event-id");

        if(header == null){
            throw new IllegalStateException("Outbox event ID header is missing");
        }

        Long eventId = Long.parseLong(new String(header.value(), StandardCharsets.UTF_8));

        boolean firstProcessing = processedEventService.markAsProcessed(eventId, KafkaConsumerGroups.PAYMENT_GROUP);

        if(!firstProcessing){
            log.info("Duplicate payment event ignored. Event ID: {}", eventId);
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
