package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.outbox.ProcessedEventService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class PaymentEventConsumerTest {

    private PaymentEventConsumer paymentEventConsumer;
    private ProcessedEventService processedEventService;

    @BeforeEach
    void setUp(){
        processedEventService = Mockito.mock(ProcessedEventService.class);
        paymentEventConsumer = new PaymentEventConsumer(processedEventService);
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

        record.headers().add(
                "outbox-event-id",
                "1".getBytes(StandardCharsets.UTF_8)
        );

        assertDoesNotThrow(
                () -> paymentEventConsumer.consumePaymentEvent(record)
        );
    }

}
