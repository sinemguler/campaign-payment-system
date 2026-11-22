package com.example.campaignpaymentsystem.constants;

 public final class KafkaConsumerGroups {

     private KafkaConsumerGroups() {
     }

     public static final String PAYMENT_GROUP = "payment-group";
     public static final String CUSTOMER_GROUP = "customer-group";
     public static final String CAMPAIGN_GROUP = "campaign-group";
     public static final String CUSTOMER_CAMPAIGN_GROUP = "customer-campaign-group";
}
