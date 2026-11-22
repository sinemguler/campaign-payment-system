package com.example.campaignpaymentsystem.exception;

public class PaymentNotFoundException extends RuntimeException{

    public PaymentNotFoundException(String message){
        super(message);
    }
}
