package com.example.success;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SeniorCareApplication {

    public static void main(String[] args) {
        SpringApplication.run(SeniorCareApplication.class, args);
    }
}
