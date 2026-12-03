package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.exception.DltReplayFailedException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.kafka.dlt.DltMessageReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class DltReplayService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final DltMessageReader dltMessageReader;

    private static final Set<String> ALLOWED_TOPICS = Set.of(
            KafkaTopics.PAYMENT_CREATED,
            KafkaTopics.CUSTOMER_CREATED,
            KafkaTopics.CAMPAIGN_CREATED,
            KafkaTopics.CUSTOMER_JOINED_CAMPAIGN
    );

    private static final Set<String> ALLOWED_DLT_TOPICS = Set.of(
            KafkaTopics.PAYMENT_CREATED_DLT,
            KafkaTopics.CUSTOMER_CREATED_DLT,
            KafkaTopics.CAMPAIGN_CREATED_DLT,
            KafkaTopics.CUSTOMER_JOINED_CAMPAIGN_DLT
    );

    public void replay(String dltTopic, int partition, long offset) {

        if (!ALLOWED_DLT_TOPICS.contains(dltTopic)) {
            throw new IllegalArgumentException(
                    "Replay is not allowed for DLT topic: " + dltTopic);
        }

        ConsumerRecord<String, Object> record = dltMessageReader.read(dltTopic, partition, offset);

        replay(record);
    }

    public void replay(ConsumerRecord<String, Object> record){

        Header originalTopicHeader = record.headers().lastHeader("kafka_dlt-original-topic");

        if(originalTopicHeader == null){
            throw new IllegalArgumentException("Original topic header not found in DLT message");
        }

        String originalTopic = new String(
                originalTopicHeader.value(),
                StandardCharsets.UTF_8
        );

        if (!ALLOWED_TOPICS.contains(originalTopic)) {
            throw new IllegalArgumentException(
                    "Replay is not allowed for topic: " + originalTopic);
        }

        ProducerRecord<String, Object> replayRecord = new ProducerRecord<>(originalTopic, record.key(), record.value());

        record.headers().forEach(header -> {
            if(!header.key().startsWith("kafka_dlt-")){
                replayRecord.headers().add(header.key(), header.value());
            }
        });

        try {
            SendResult<String, Object> result =
                    kafkaTemplate.send(replayRecord).get(10, TimeUnit.SECONDS);

            log.info(
                    "DLT message replayed successfully. Original topic: {}, New offset: {}",
                    originalTopic,
                    result.getRecordMetadata().offset()
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to replay DLT message. Original topic: {}",
                    originalTopic,
                    exception
            );

            throw new DltReplayFailedException("DLT replay failed", exception);
        }

        log.info("DLT message replayed. Original topic: {}", originalTopic);
    }

}
