package com.example.weather.service;

import com.example.weather.model.WeatherData;
import com.example.weather.repository.WeatherDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseService {

    private final WeatherDataRepository weatherDataRepository;
    private final WeatherService weatherService;

    private final List<String> MONITORED_CITIES = List.of("London", "New York", "Tokyo", "Paris", "Sydney");

    // Clean up old records every day at 2 AM
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupOldRecords() {
        log.info("Starting cleanup of old weather records");
        LocalDateTime cutoffDate = LocalDateTime.now().minusMonths(1);
        List<WeatherData> oldRecords = weatherDataRepository.findByCreatedAtBetween(
                LocalDateTime.MIN, cutoffDate);

        if (!oldRecords.isEmpty()) {
            weatherDataRepository.deleteAll(oldRecords);
            log.info("Deleted {} old records", oldRecords.size());
        }
    }

    // Monitor database health every 5 minutes
    @Scheduled(fixedRate = 300000)
    public void monitorDatabaseHealth() {
        try {
            long count = weatherDataRepository.count();
            long recentCount = weatherDataRepository.countRecentRecords(LocalDateTime.now().minusHours(24));
            log.info("Database health check - Total records: {}, Last 24h: {}", count, recentCount);
        } catch (Exception e) {
            log.error("Database health check failed: {}", e.getMessage());
        }
    }

    // Update weather data for monitored cities every hour
    @Scheduled(fixedRate = 3600000)
    public void refreshMonitoredCitiesWeather() {
        log.info("Starting scheduled weather update for monitored cities");

        for (String city : MONITORED_CITIES) {
            try {
                weatherService.fetchAndSaveWeatherData(city);
                log.info("Successfully updated weather for: {}", city);
            } catch (Exception e) {
                log.error("Failed to update weather for {}: {}", city, e.getMessage());
            }

            // Add delay between API calls to avoid rate limiting
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}