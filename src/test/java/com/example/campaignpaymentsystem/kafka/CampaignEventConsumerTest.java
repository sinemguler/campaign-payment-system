package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.kafka.consumer.CampaignEventConsumer;
import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CampaignEventConsumerTest {

    private CampaignEventConsumer campaignEventConsumer;
    private KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @BeforeEach
    void setUp(){
        kafkaEventIdempotencyService = Mockito.mock(KafkaEventIdempotencyService.class);
        campaignEventConsumer = new CampaignEventConsumer(kafkaEventIdempotencyService);
    }


    @Test
    void shouldConsumerCampaignCreatedEvent(){
        CampaignCreatedEvent event = CampaignCreatedEvent.builder()
                .campaignId(1L)
                .name("test")
                .build();

        ConsumerRecord<String, CampaignCreatedEvent> record =
                new ConsumerRecord<>("campaign-topic", 0, 0L, "campaign-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CAMPAIGN_GROUP
        )).thenReturn(true);

        assertDoesNotThrow(
                () -> campaignEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CAMPAIGN_GROUP
        );
    }

    @Test
    void shouldIgnoreDuplicateCampaignEvent() {

        CampaignCreatedEvent event = CampaignCreatedEvent.builder()
                .campaignId(1L)
                .name("test")
                .build();

        ConsumerRecord<String, CampaignCreatedEvent> record =
                new ConsumerRecord<>("campaign-topic", 0, 0L, "campaign-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.CAMPAIGN_GROUP
        )).thenReturn(false);

        assertDoesNotThrow(
                () -> campaignEventConsumer.consume(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.CAMPAIGN_GROUP
        );
    }

}
