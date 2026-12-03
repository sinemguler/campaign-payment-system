package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.constants.KafkaConsumerGroups;
import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.kafka.consumer.PaymentEventConsumer;
import com.example.campaignpaymentsystem.kafka.service.KafkaEventIdempotencyService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PaymentEventConsumerTest {

    private PaymentEventConsumer paymentEventConsumer;
    private KafkaEventIdempotencyService kafkaEventIdempotencyService;

    @BeforeEach
    void setUp(){
        kafkaEventIdempotencyService = Mockito.mock(KafkaEventIdempotencyService.class);
        paymentEventConsumer = new PaymentEventConsumer(kafkaEventIdempotencyService);
    }


    @Test
    void shouldConsumerPaymentCreatedEvent(){
        PaymentCreatedEvent event = PaymentCreatedEvent.builder()
                .paymentId(10L)
                .customerId(1L)
                .amount(new BigDecimal("100.00"))
                .paymentStatus("PENDING")
                .paymentDate(LocalDateTime.now())
                .build();

        ConsumerRecord<String, PaymentCreatedEvent> record =
                new ConsumerRecord<>("payment-topic", 0, 0L, "payment-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.PAYMENT_GROUP
        )).thenReturn(true);

        assertDoesNotThrow(
                () -> paymentEventConsumer.consumePaymentEvent(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.PAYMENT_GROUP
        );
    }

    @Test
    void shouldIgnoreDuplicatePaymentEvent() {

        PaymentCreatedEvent event = PaymentCreatedEvent.builder()
                .paymentId(10L)
                .customerId(1L)
                .amount(new BigDecimal("100.00"))
                .paymentStatus("PENDING")
                .paymentDate(LocalDateTime.now())
                .build();

        ConsumerRecord<String, PaymentCreatedEvent> record =
                new ConsumerRecord<>("payment-topic", 0, 0L, "payment-10", event);

        when(kafkaEventIdempotencyService.isFirstProcessing(
                record,
                KafkaConsumerGroups.PAYMENT_GROUP
        )).thenReturn(false);

        assertDoesNotThrow(
                () -> paymentEventConsumer.consumePaymentEvent(record)
        );

        verify(kafkaEventIdempotencyService).isFirstProcessing(
                record,
                KafkaConsumerGroups.PAYMENT_GROUP
        );
    }

}
