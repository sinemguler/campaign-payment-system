package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.exception.DltReplayFailedException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.kafka.dlt.DltMessageReader;
import com.example.campaignpaymentsystem.repository.DltReplayRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.RetriableException;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class DltReplayService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final DltMessageReader dltMessageReader;
    private final DltReplayRepository dltReplayRepository;

    private static final int REPLAY_TIMEOUT_SECONDS = 10;
    private static final String ORIGINAL_TOPIC_HEADER = "kafka_dlt-original-topic";
    private static final String DLT_HEADER_PREFIX = "kafka_dlt-";
    private static final int MAX_ERROR_LENGTH = 500;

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

    private void replay(ConsumerRecord<String, Object> record) {
        String dltTopic = record.topic();
        int partition = record.partition();
        long offset = record.offset();

        if (!ALLOWED_DLT_TOPICS.contains(dltTopic)) {
            throw new IllegalArgumentException("Replay is not allowed for DLT topic: " + dltTopic);
        }

        Header originalTopicHeader = record.headers().lastHeader(ORIGINAL_TOPIC_HEADER);

        if (originalTopicHeader == null) {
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
            if (!header.key().startsWith(DLT_HEADER_PREFIX)) {
                replayRecord.headers().add(header.key(), header.value());
            }
        });

        int inserted = dltReplayRepository.createReplayRecordIfAbsent(dltTopic, partition, offset);

        if (inserted == 0) {
            throw new IllegalStateException("This DLT message has already been replayed or attempted.");
        }

        try {
            SendResult<String, Object> result =
                    kafkaTemplate.send(replayRecord).get(REPLAY_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            int updated = dltReplayRepository.markAsCompleted(dltTopic, partition, offset, LocalDateTime.now(), result.getRecordMetadata().offset());

            checkUpdateResult(updated, "COMPLETED", dltTopic, partition, offset, null);
            log.info(
                    "DLT message replayed successfully. Original topic: {}, New offset: {}",
                    originalTopic,
                    result.getRecordMetadata().offset()
            );

        } catch (TimeoutException exception) {
            int updated = dltReplayRepository.markAsAmbiguous(dltTopic, partition, offset, getErrorMessage(exception));
            checkUpdateResult(updated, "AMBIGUOUS", dltTopic, partition, offset, exception);
            throw new DltReplayFailedException("DLT replay result is unknown", exception);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            int updated = dltReplayRepository.markAsAmbiguous(dltTopic, partition, offset, getErrorMessage(exception));
            checkUpdateResult(updated, "AMBIGUOUS", dltTopic, partition, offset, exception);

            throw new DltReplayFailedException("DLT replay was interrupted", exception);

        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
            if(isAmbiguousFailure(cause)){
                int updated = dltReplayRepository.markAsAmbiguous(
                        dltTopic,
                        partition,
                        offset,
                        getErrorMessage(cause)
                );

                checkUpdateResult(updated, "AMBIGUOUS", dltTopic, partition, offset, exception);

                throw new DltReplayFailedException("DLT replay result is unknown", exception);
            }
            int updated = dltReplayRepository.markAsFailed(dltTopic, partition, offset, getErrorMessage(cause));
            checkUpdateResult(updated, "FAILED", dltTopic, partition, offset, exception);
            throw new DltReplayFailedException("DLT replay failed", exception);
        }
    }

    private String getErrorMessage(Throwable exception) {
        Throwable cause = exception.getCause();

        String errorMessage = (cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()) ? cause.getMessage() : exception.getMessage();
        if (errorMessage == null || errorMessage.isBlank()) {
            return "Unknown error";
        }
        String normalized = errorMessage.trim();
        return normalized.length() > MAX_ERROR_LENGTH ? normalized.substring(0, MAX_ERROR_LENGTH) : normalized;
    }

    private void checkUpdateResult(int updated, String status, String dltTopic, int partition, long offset, Throwable cause) {
        if (updated != 1) {
            log.error(
                    "Failed to update DLT replay status. Status: {}, Topic: {}, Partition: {}, Offset: {}",
                    status,
                    dltTopic,
                    partition,
                    offset
            );

            throw new DltReplayFailedException("Failed to update DLT replay status to " + status, cause);
        }
    }

    private boolean isAmbiguousFailure(Throwable exception){
        Throwable current = exception;
        while(current != null){
            if(current instanceof RetriableException){
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

}
