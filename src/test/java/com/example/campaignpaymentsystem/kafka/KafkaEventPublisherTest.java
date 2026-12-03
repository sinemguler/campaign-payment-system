package com.example.campaignpaymentsystem.kafka;

import com.example.campaignpaymentsystem.event.PaymentCreatedEvent;
import com.example.campaignpaymentsystem.kafka.producer.KafkaEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.support.SendResult;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class KafkaEventPublisherTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;
    @InjectMocks
    private KafkaEventPublisher kafkaEventPublisher;

    @Test
    void publish_shouldSendEventSuccessfully(){
        PaymentCreatedEvent paymentCreatedEvent = PaymentCreatedEvent.builder()
                .paymentId(1L).customerId(10L).build();

        when(kafkaTemplate.send(
                eq(KafkaTopics.PAYMENT_CREATED),
                eq("1"),
                any(Object.class)
        )).thenReturn(CompletableFuture.completedFuture(null));

        kafkaEventPublisher.publish(KafkaTopics.PAYMENT_CREATED, "1", paymentCreatedEvent);

        verify(kafkaTemplate, times(1)).send(eq(KafkaTopics.PAYMENT_CREATED), eq("1"), eq(paymentCreatedEvent));
    }

    @Test
    void publish_shouldHandleKafkaSendFailure() {

        PaymentCreatedEvent event = PaymentCreatedEvent.builder()
                .paymentId(1L)
                .customerId(10L)
                .build();

        CompletableFuture<SendResult<String, Object>> failedFuture =
                new CompletableFuture<>();

        failedFuture.completeExceptionally(
                new RuntimeException("Kafka connection failed")
        );

        when(kafkaTemplate.send(
                eq(KafkaTopics.PAYMENT_CREATED),
                eq("1"),
                any(Object.class)
        )).thenReturn(failedFuture);

        assertDoesNotThrow(() ->
                kafkaEventPublisher.publish(
                        KafkaTopics.PAYMENT_CREATED,
                        "1",
                        event
                )
        );

        verify(kafkaTemplate).send(
                eq(KafkaTopics.PAYMENT_CREATED),
                eq("1"),
                eq(event)
        );
    }

}
