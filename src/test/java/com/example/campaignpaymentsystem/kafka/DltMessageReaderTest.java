
package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.exception.DltMessageNotFoundException;
import com.example.campaignpaymentsystem.kafka.dlt.DltMessageReader;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.ConsumerFactory;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DltMessageReaderTest {

    @Mock
    private ConsumerFactory<String, Object> consumerFactory;

    @Mock
    private Consumer<String, Object> consumer;

    @InjectMocks
    private DltMessageReader dltMessageReader;

    @Test
    void shouldReturnMessageWhenOffsetExists() {

        String topic = "payment-created-topic-dlt";
        int partition = 0;
        long offset = 10L;

        TopicPartition topicPartition = new TopicPartition(topic, partition);

        ConsumerRecord<String, Object> expectedRecord =
                new ConsumerRecord<>(topic, partition, offset, "key", "value");
        @SuppressWarnings("deprecation")
        ConsumerRecords<String, Object> records =
                new ConsumerRecords<>(
                        Map.of(topicPartition, List.of(expectedRecord))
                );

        when(consumerFactory.createConsumer("dlt-replay-reader"))
                .thenReturn(consumer);

        when(consumer.poll(any()))
                .thenReturn(records);

        ConsumerRecord<String, Object> result =
                dltMessageReader.read(topic, partition, offset);

        assertNotNull(result);
        assertEquals(offset, result.offset());
        assertEquals("value", result.value());

        verify(consumer).assign(List.of(topicPartition));
        verify(consumer).seek(topicPartition, offset);
    }

    @Test
    void shouldThrowExceptionWhenOffsetDoesNotExist() {

        String topic = "payment-created-topic-dlt";
        int partition = 0;
        long requestedOffset = 10L;

        TopicPartition topicPartition = new TopicPartition(topic, partition);

        ConsumerRecord<String, Object> nextRecord =
                new ConsumerRecord<>(topic, partition, 11L, "key", "value");

        @SuppressWarnings("deprecation")
        ConsumerRecords<String, Object> records =
                new ConsumerRecords<>(
                        Map.of(topicPartition, List.of(nextRecord))
                );

        when(consumerFactory.createConsumer("dlt-replay-reader"))
                .thenReturn(consumer);

        when(consumer.poll(any()))
                .thenReturn(records);

        assertThrows(
                DltMessageNotFoundException.class,
                () -> dltMessageReader.read(topic, partition, requestedOffset)
        );

        verify(consumer).seek(topicPartition, requestedOffset);
    }

    @Test
    void shouldThrowExceptionWhenMessageIsNotFoundBeforeDeadline() {

        String topic = "payment-created-topic-dlt";
        int partition = 0;
        long offset = 10L;

        TopicPartition topicPartition = new TopicPartition(topic, partition);

        ConsumerRecords<String, Object> emptyRecords = ConsumerRecords.empty();

        when(consumerFactory.createConsumer("dlt-replay-reader"))
                .thenReturn(consumer);

        when(consumer.poll(any()))
                .thenReturn(emptyRecords);

        DltMessageNotFoundException exception = assertThrows(
                DltMessageNotFoundException.class,
                () -> dltMessageReader.read(topic, partition, offset)
        );

        verify(consumer).assign(List.of(topicPartition));
        verify(consumer).seek(topicPartition, offset);

        assertTrue(exception.getMessage().contains(topic));
        assertTrue(exception.getMessage().contains("Partition: " + partition));
        assertTrue(exception.getMessage().contains("Offset: " + offset));
    }
}
