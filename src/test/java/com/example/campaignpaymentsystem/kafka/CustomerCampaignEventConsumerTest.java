package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import com.example.campaignpaymentsystem.kafka.consumer.CustomerCampaignEventConsumer;
import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CustomerCampaignEventConsumerTest {
    private CustomerCampaignEventConsumer customerCampaignEventConsumer;
    private KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @BeforeEach
    void setUp(){
        kafkaEventIdempotencyService = Mockito.mock(KafkaEventIdempotencyService.class);
        customerCampaignEventConsumer = new CustomerCampaignEventConsumer(kafkaEventIdempotencyService);
    }


    @Test
    void shouldConsumerCustomerJoinedCampaignEvent(){
        CustomerJoinedCampaignEvent event = CustomerJoinedCampaignEvent.builder()
                .campaignId(1L)
                .customerId(1L)
                .build();

        ConsumerRecord<String, CustomerJoinedCampaignEvent> record =
                new ConsumerRecord<>("customer-campaign-topic", 0, 0L, "customer-campaign-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP
        )).thenReturn(true);

        assertDoesNotThrow(
                () -> customerCampaignEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP
        );
    }

    @Test
    void shouldIgnoreDuplicateCustomerCampaignEvent() {

        CustomerJoinedCampaignEvent event = CustomerJoinedCampaignEvent.builder()
                .campaignId(1L)
                .customerId(1L)
                .build();

        ConsumerRecord<String, CustomerJoinedCampaignEvent> record =
                new ConsumerRecord<>("customer-campaign-topic", 0, 0L, "customer-campaign-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP
        )).thenReturn(false);

        assertDoesNotThrow(
                () -> customerCampaignEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CUSTOMER_CAMPAIGN_GROUP
        );
    }

}
