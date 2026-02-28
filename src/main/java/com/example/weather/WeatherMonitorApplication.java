package com.example.weather;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.r2dbc.R2dbcAutoConfiguration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = {
        R2dbcAutoConfiguration.class
})
@EnableCaching
@EnableScheduling
public class WeatherMonitorApplication {
    public static void main(String[] args) {
        SpringApplication.run(WeatherMonitorApplication.class, args);
    }
}