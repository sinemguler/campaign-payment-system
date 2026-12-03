package com.example.campaignpaymentsystem.config;

import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> kafkaTemplate){

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        FixedBackOff fixedBackOff = new FixedBackOff(2000L, 2L);

        return new DefaultErrorHandler(recoverer, fixedBackOff);
    }

    @Bean
    public NewTopic paymentCreatedDltTopic() {
        return new NewTopic(KafkaTopics.PAYMENT_CREATED_DLT, 1, (short) 1);
    }

    @Bean
    public NewTopic customerCreatedDltTopic() {
        return new NewTopic(KafkaTopics.CUSTOMER_CREATED_DLT, 1, (short) 1);
    }

    @Bean
    public NewTopic campaignCreatedDltTopic() {
        return new NewTopic(KafkaTopics.CAMPAIGN_CREATED_DLT, 1, (short) 1);
    }

    @Bean
    public NewTopic customerJoinedCampaignDltTopic() {
        return new NewTopic(KafkaTopics.CUSTOMER_JOINED_CAMPAIGN_DLT, 1, (short) 1);
    }

}
