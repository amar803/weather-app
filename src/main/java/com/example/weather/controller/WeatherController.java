package com.example.weather.controller;

import com.example.weather.model.WeatherData;
import com.example.weather.service.WeatherService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
@Slf4j
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/{city}")
    public ResponseEntity<?> getWeather(@PathVariable @NotBlank String city) {
        log.info("GET request for weather in city: {}", city);

        try {
            WeatherData cachedData = weatherService.getWeatherForCity(city);

            if (cachedData != null) {
                log.info("Returning cached data for city: {}", city);
                return ResponseEntity.ok(cachedData);
            }

            WeatherData freshData = weatherService.fetchAndSaveWeatherData(city);
            return ResponseEntity.ok(freshData);

        } catch (Exception e) {
            log.error("Error processing weather request for {}: {}", city, e.getMessage());

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to fetch weather data");
            errorResponse.put("message", e.getMessage());
            errorResponse.put("city", city);

            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @PostMapping("/refresh/{city}")
    public ResponseEntity<?> refreshWeather(@PathVariable @NotBlank String city) {
        log.info("POST request to refresh weather for city: {}", city);

        try {
            WeatherData freshData = weatherService.fetchAndSaveWeatherData(city);
            return ResponseEntity.ok(freshData);
        } catch (Exception e) {
            log.error("Error refreshing weather for {}: {}", city, e.getMessage());

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to refresh weather data");
            errorResponse.put("message", e.getMessage());

            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @GetMapping(value = "/reactive/{city}", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Mono<ResponseEntity<WeatherData>> getWeatherReactive(@PathVariable @NotBlank String city) {
        log.info("Reactive GET request for weather in city: {}", city);

        return weatherService.fetchWeatherReactive(city)
                .flatMap(weatherService::saveWeatherData)
                .map(ResponseEntity::ok)
                .timeout(Duration.ofSeconds(10))
                .onErrorResume(e -> {
                    log.error("Reactive request failed for {}: {}", city, e.getMessage());
                    return Mono.just(ResponseEntity.status(503).build());
                });
    }

    @GetMapping(value = "/stream/{city}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<WeatherData> streamWeather(@PathVariable @NotBlank String city) {
        log.info("SSE stream requested for city: {}", city);

        return weatherService.fetchWeatherReactive(city)
                .flatMap(weatherService::saveWeatherData)
                .repeatWhen(phase -> phase.delayElements(Duration.ofSeconds(30)))
                .doOnNext(data -> log.info("Streaming weather update for {}: {}°C", city, data.getTemperature()));
    }
}