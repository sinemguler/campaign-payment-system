package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import com.example.campaignpaymentsystem.kafka.consumer.CustomerEventConsumer;
import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CustomerEventConsumerTest {
    private CustomerEventConsumer customerEventConsumer;
    private KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @BeforeEach
    void setUp(){
        kafkaEventIdempotencyService = Mockito.mock(KafkaEventIdempotencyService.class);
        customerEventConsumer = new CustomerEventConsumer(kafkaEventIdempotencyService);
    }


    @Test
    void shouldConsumerCustomerCreatedEvent(){
        CustomerCreatedEvent event = CustomerCreatedEvent.builder()
                .customerId(1L)
                .name("test")
                .build();

        ConsumerRecord<String, CustomerCreatedEvent> record =
                new ConsumerRecord<>("customer-topic", 0, 0L, "customer-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_GROUP
        )).thenReturn(true);

        assertDoesNotThrow(
                () -> customerEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_GROUP
        );
    }

    @Test
    void shouldIgnoreDuplicateCampaignEvent() {

        CustomerCreatedEvent event = CustomerCreatedEvent.builder()
                .customerId(1L)
                .name("test")
                .build();

        ConsumerRecord<String, CustomerCreatedEvent> record =
                new ConsumerRecord<>("customer-topic", 0, 0L, "customer-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_GROUP
        )).thenReturn(false);

        assertDoesNotThrow(
                () -> customerEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_GROUP
        );
    }
}
