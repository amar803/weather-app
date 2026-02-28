package com.example.weather.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableJpaRepositories(basePackages = "com.example.weather.repository")
@EnableTransactionManagement
public class DatabaseConfig {
    // Database configuration if needed
}