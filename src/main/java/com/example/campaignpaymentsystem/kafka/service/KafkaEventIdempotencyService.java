package com.example.campaignpaymentsystem.kafka.service;

import com.example.campaignpaymentsystem.outbox.ProcessedEventService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class KafkaEventIdempotencyService {

    private final ProcessedEventService processedEventService;

    public boolean isFirstProcessing(ConsumerRecord<?,?> record, String consumerName){
        Header header = record.headers().lastHeader("outbox-event-id");

        if(header == null){
            throw new IllegalStateException("Outbox event ID header is missing");
        }

        Long eventId = Long.parseLong(new String(header.value(), StandardCharsets.UTF_8));

        return processedEventService.markAsProcessed(eventId, consumerName);
    }
}
