package com.teesnap.prorator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Subscription Prorator application.
 *
 * <p>This Spring Boot application provides a REST API and web UI for calculating
 * prorated billing when users change subscription plans mid-cycle.</p>
 *
 * @author Teesnap Development
 * @version 1.0.0
 */
@SpringBootApplication
public class SubscriptionProratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SubscriptionProratorApplication.class, args);
    }
}

