
package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.exception.DltReplayFailedException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.kafka.dlt.DltMessageReader;
import com.example.campaignpaymentsystem.repository.DltReplayRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.errors.RetriableException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DltReplayServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private DltMessageReader dltMessageReader;

    @Mock
    private DltReplayRepository dltReplayRepository;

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

        @SuppressWarnings("unchecked")
        SendResult<String, Object> sendResult = mock(SendResult.class);
        RecordMetadata metadata = mock(RecordMetadata.class);

        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(metadata.offset()).thenReturn(20L);

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        when(dltMessageReader.read(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(record);

        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);

        when(dltReplayRepository.markAsCompleted(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                any(),
                eq(20L)
        )).thenReturn(1);

        dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<ProducerRecord<String, Object>> captor =
                (ArgumentCaptor<ProducerRecord<String, Object>>)
                        (ArgumentCaptor<?>) ArgumentCaptor.forClass(ProducerRecord.class);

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

        when(dltMessageReader.read(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(record);

        assertThrows(
                IllegalArgumentException.class,
                () -> dltReplayService.replay(
                        KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
                )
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

        when(dltMessageReader.read(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(record);

        assertThrows(
                IllegalArgumentException.class,
                () -> dltReplayService.replay(
                        KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
                )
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

        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(failedFuture);

        when(dltMessageReader.read(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(record);

        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);

        when(dltReplayRepository.markAsFailed(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                anyString()
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(
                        KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
                )
        );

        verify(kafkaTemplate).send(ArgumentMatchers.<ProducerRecord<String, Object>>any());
    }

    @Test
    void shouldThrowExceptionWhenDltMessageHasAlreadyBeenReplayed() {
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

        when(dltMessageReader.read(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(record);

        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(0);

        assertThrows(
                IllegalStateException.class,
                () -> dltReplayService.replay(
                        KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
                )
        );

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void shouldThrowDltReplayFailedExceptionWhenKafkaSendTimesOut() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future = mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS)).thenThrow(new TimeoutException());

        when(dltReplayRepository.markAsAmbiguous(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                eq("Unknown error")
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Unknown error"
        );
    }

    @Test
    void shouldThrowDltReplayFailedExceptionWhenKafkaSendIsInterrupted() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future = mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS))
                .thenThrow(new InterruptedException("Thread interrupted"));

        when(dltReplayRepository.markAsAmbiguous(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                eq("Thread interrupted")
        )).thenReturn(1);

        try {
            assertThrows(
                    DltReplayFailedException.class,
                    () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
            );

            assertTrue(Thread.currentThread().isInterrupted());

            verify(dltReplayRepository).markAsAmbiguous(
                    KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Thread interrupted"
            );
        } finally {
            assertTrue(Thread.interrupted());
        }
    }

    @Test
    void shouldMarkReplayAsAmbiguousWhenExecutionExceptionContainsRetriableException() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future = mock(CompletableFuture.class);

        RuntimeException cause = new RuntimeException(
                "Wrapper exception",
                new RetriableException("Broker temporarily unavailable") {}
        );

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS))
                .thenThrow(new ExecutionException(cause));

        when(dltReplayRepository.markAsAmbiguous(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                eq("Broker temporarily unavailable")
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Broker temporarily unavailable"
        );

        verify(dltReplayRepository, never()).markAsFailed(
                anyString(), anyInt(), anyLong(), anyString()
        );
    }

    @Test
    void shouldThrowDltReplayFailedExceptionWhenReplayStatusCannotBeUpdated(){
        ConsumerRecord<String, Object> record = createTestRecord();

        @SuppressWarnings("unchecked")
        SendResult<String, Object> sendResult = mock(SendResult.class);
        RecordMetadata metadata = mock(RecordMetadata.class);

        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(metadata.offset()).thenReturn(20L);

        CompletableFuture<SendResult<String, Object>> future =
                CompletableFuture.completedFuture(sendResult);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(dltReplayRepository.markAsCompleted(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                any(),
                anyLong()
        )).thenReturn(0);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsCompleted(
                eq(KafkaTopics.PAYMENT_CREATED_DLT),
                eq(0),
                eq(10L),
                any(),
                anyLong()
        );
    }

    private ConsumerRecord<String, Object> createTestRecord() {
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

        return record;
    }

    @Test
    void shouldUseFallbackMessageWhenCauseHasNoMessage() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();

        TimeoutException exception = new TimeoutException("  Fallback message  ");
        exception.initCause(new RuntimeException());

        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS)).thenThrow(exception);

        when(dltReplayRepository.markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Fallback message"
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Fallback message"
        );
    }

    @Test
    void shouldReturnUnknownErrorWhenErrorMessageIsBlank() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS))
                .thenThrow(new TimeoutException("   "));

        when(dltReplayRepository.markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Unknown error"
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Unknown error"
        );
    }

    @Test
    void shouldTruncateErrorMessageWhenItExceedsMaximumLength() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();

        String longMessage = "x".repeat(600);
        String expectedMessage = longMessage.substring(0, 500);
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS))
                .thenThrow(new TimeoutException(longMessage));

        when(dltReplayRepository.markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                expectedMessage
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, expectedMessage
        );
    }

    @Test
    void shouldUseFallbackMessageWhenCauseMessageIsBlank() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();

        TimeoutException exception = new TimeoutException("Fallback message");
        exception.initCause(new RuntimeException("   "));
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any())).thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS)).thenThrow(exception);

        when(dltReplayRepository.markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Fallback message"
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Fallback message"
        );
    }

    @Test
    void shouldUseCauseMessageWhenCauseHasValidMessage() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();

        TimeoutException exception = new TimeoutException("Original message");
        exception.initCause(new RuntimeException("Cause message"));

        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS)).thenThrow(exception);

        when(dltReplayRepository.markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Cause message"
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsAmbiguous(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Cause message"
        );
    }

    @Test
    void shouldMarkReplayAsFailedWhenExecutionExceptionHasNoCause() throws Exception {
        ConsumerRecord<String, Object> record = createTestRecord();

        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future =
                mock(CompletableFuture.class);

        when(dltMessageReader.read(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L))
                .thenReturn(record);
        when(dltReplayRepository.createReplayRecordIfAbsent(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L
        )).thenReturn(1);
        when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, Object>>any()))
                .thenReturn(future);
        when(future.get(10, TimeUnit.SECONDS))
                .thenThrow(new ExecutionException("Execution failed", null));

        when(dltReplayRepository.markAsFailed(
                KafkaTopics.PAYMENT_CREATED_DLT,
                0,
                10L,
                "Execution failed"
        )).thenReturn(1);

        assertThrows(
                DltReplayFailedException.class,
                () -> dltReplayService.replay(KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L)
        );

        verify(dltReplayRepository).markAsFailed(
                KafkaTopics.PAYMENT_CREATED_DLT, 0, 10L, "Execution failed"
        );
    }
}
