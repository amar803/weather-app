package com.example.weather.health;

import com.example.weather.client.WeatherApiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class WeatherApiHealthIndicator implements HealthIndicator {

    private final WeatherApiClient weatherApiClient;

    @Override
    public Health health() {
        try {
            // Try to fetch weather for a test city (London)
            weatherApiClient.getWeather("London").block(Duration.ofSeconds(2));
            return Health.up()
                    .withDetail("api", "reachable")
                    .withDetail("latency", "OK")
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("api", "unreachable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}