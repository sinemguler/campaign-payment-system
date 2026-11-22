package com.example.campaignpaymentsystem.kafka;

public final class KafkaTopics {

    private KafkaTopics() {
    }

    public static final String PAYMENT_CREATED = "payment-created-topic";
    public static final String CUSTOMER_CREATED = "customer-created-topic";
    public static final String CAMPAIGN_CREATED = "campaign-created-topic";
    public static final String CUSTOMER_JOINED_CAMPAIGN = "customer-joined-campaign-topic";

}