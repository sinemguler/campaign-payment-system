package com.example.campaignpaymentsystem.exception;

public class CustomerCampaignNotFoundException extends RuntimeException{
    public CustomerCampaignNotFoundException(String message){
        super(message);
    }
}
