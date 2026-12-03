
package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.exception.DltReplayFailedException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.kafka.dlt.DltMessageReader;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DltReplayServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private DltMessageReader dltMessageReader;

    @InjectMocks
    private DltReplayService dltReplayService;

    @Test
    void shouldReplayMessageSuccessfully() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>(
                        KafkaTopics.PAYMENT_CREATED_DLT,
                        0,
                        10L,
                        "key",
                        "payment data"
                );

        record.headers().add(
                "kafka_dlt-original-topic",
                KafkaTopics.PAYMENT_CREATED.getBytes(StandardCharsets.UTF_8)
        );

        record.headers().add(
                "trace-id",
                "test-123".getBytes(StandardCharsets.UTF_8)
        );

        SendResult<String, Object> sendResult = mock(SendResult.class);
        RecordMetadata metadata = mock(RecordMetadata.class);

        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(metadata.offset()).thenReturn(20L);

        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        dltReplayService.replay(record);

        ArgumentCaptor<ProducerRecord<String, Object>> captor =
                ArgumentCaptor.forClass(ProducerRecord.class);

        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, Object> replayRecord = captor.getValue();

        assertEquals(KafkaTopics.PAYMENT_CREATED, replayRecord.topic());
        assertEquals("key", replayRecord.key());
        assertEquals("payment data", replayRecord.value());

        assertNotNull(replayRecord.headers().lastHeader("trace-id"));
        assertNull(replayRecord.headers().lastHeader("kafka_dlt-original-topic"));
    }

    @Test
    void shouldThrowExceptionWhenOriginalTopicHeaderIsMissing() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>(
                        KafkaTopics.PAYMENT_CREATED_DLT,
                        0,
                        10L,
                        "key",
                        "payment data"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> dltReplayService.replay(record)
        );

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void shouldThrowExceptionWhenOriginalTopicIsNotAllowed() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>(
                        KafkaTopics.PAYMENT_CREATED_DLT,
                        0,
                        10L,
                        "key",
                        "payment data"
                );

        record.headers().add(
                "kafka_dlt-original-topic",
                "unauthorized-topic".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> dltReplayService.replay(record)
        );

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void shouldThrowExceptionWhenDltTopicIsNotAllowed() {

        assertThrows(
                IllegalArgumentException.class,
                () -> dltReplayService.replay(
                        "unauthorized-topic-dlt",
                        0,
                        10L
                )
        );

        verifyNoInteractions(dltMessageReader);
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void shouldThrowDltReplayFailedExceptionWhenKafkaSendFails() {

        ConsumerRecord<String, Object> record =
                new ConsumerRecord<>(
                        KafkaTopics.PAYMENT_CREATED_DLT,
                        0,
                        10L,
                        "key",
                        "payment data"
                );

        record.headers().add(
                "kafka_dlt-original-topic",
                KafkaTopics.PAYMENT_CREATED.getBytes(StandardCharsets.UTF_8)
        );

        CompletableFuture<SendResult<String, Object>> failedFuture =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka send failed")
                );

        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(failedFuture);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(record)
        );

        verify(kafkaTemplate).send(any(ProducerRecord.class));
    }
}
