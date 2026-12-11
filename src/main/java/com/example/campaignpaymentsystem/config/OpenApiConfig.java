package com.example.campaignpaymentsystem.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campaignPaymentOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Campaign Payment System API")
                        .description("REST API for customer management, campaigns, campaign participation and payments.")
                        .version("1.0.0"));
    }
}
