package com.example.campaignpaymentsystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampaignPaymentSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(CampaignPaymentSystemApplication.class, args);
	}

}
