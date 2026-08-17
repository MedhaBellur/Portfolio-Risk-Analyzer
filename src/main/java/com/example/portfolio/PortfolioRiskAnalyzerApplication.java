package com.example.portfolio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the application.
 *
 * @EnableScheduling turns on Spring's @Scheduled annotation support so our
 * PriceUpdateScheduler can run automatically in the background.
 */
@SpringBootApplication
@EnableScheduling
public class PortfolioRiskAnalyzerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortfolioRiskAnalyzerApplication.class, args);
    }
}
