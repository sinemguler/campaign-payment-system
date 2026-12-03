package com.example.campaignpaymentsystem.kafka;

public final class KafkaTopics {

    private KafkaTopics() {
    }

    public static final String PAYMENT_CREATED = "payment-created-topic";
    public static final String CUSTOMER_CREATED = "customer-created-topic";
    public static final String CAMPAIGN_CREATED = "campaign-created-topic";
    public static final String CUSTOMER_JOINED_CAMPAIGN = "customer-joined-campaign-topic";

    public static final String PAYMENT_CREATED_DLT = PAYMENT_CREATED + "-dlt";
    public static final String CUSTOMER_CREATED_DLT = CUSTOMER_CREATED + "-dlt";
    public static final String CAMPAIGN_CREATED_DLT = CAMPAIGN_CREATED + "-dlt";
    public static final String CUSTOMER_JOINED_CAMPAIGN_DLT = CUSTOMER_JOINED_CAMPAIGN + "-dlt";

}