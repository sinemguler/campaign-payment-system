package com.example.campaignpaymentsystem.kafka.dlt;

import com.example.campaignpaymentsystem.exception.DltMessageNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DltMessageReader {

    private final ConsumerFactory<String, Object> consumerFactory;

    public ConsumerRecord<String, Object> read(String dltTopic, int partition, long offset) {

        TopicPartition topicPartition = new TopicPartition(dltTopic, partition);

        try(Consumer<String, Object> consumer = consumerFactory.createConsumer("dlt-replay-reader")) {

            consumer.assign(List.of(topicPartition));
            consumer.seek(topicPartition, offset);

            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();

            while (System.nanoTime() < deadline) {

                ConsumerRecords<String, Object> records =
                        consumer.poll(Duration.ofMillis(500));

                for (ConsumerRecord<String, Object> record : records.records(topicPartition)) {

                    if (record.offset() == offset) {
                        return record;
                    }

                    if (record.offset() > offset) {
                        throw new DltMessageNotFoundException(
                                "Message not found at offset: " + offset);
                    }
                }
            }

            throw new DltMessageNotFoundException("Message not found. Topic: " + dltTopic
                    + ", Partition: " + partition
                    + ", Offset: " + offset);
        }

    }


}
