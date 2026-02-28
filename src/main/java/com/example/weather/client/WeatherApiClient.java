package com.example.weather.client;

import com.example.weather.exception.ApiException;
import com.example.weather.model.WeatherResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Component
@Slf4j
public class WeatherApiClient {

    private final WebClient webClient;
    private final String apiKey;
    private final String apiUrl;

    public WeatherApiClient(
            WebClient webClient,
            @Value("${weather.api.key}") String apiKey,
            @Value("${weather.api.url}") String apiUrl) {
        this.webClient = webClient;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
    }

    public Mono<WeatherResponse> getWeather(String city) {
        log.debug("Calling weather API for city: {}", city);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(apiUrl)
                        .queryParam("q", city)
                        .queryParam("appid", apiKey)
                        .queryParam("units", "metric")
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response -> {
                    log.error("Client error calling weather API for city: {}", city);
                    return response.bodyToMono(String.class)
                            .flatMap(errorBody -> Mono.error(new ApiException(
                                    "Weather API client error: " + response.statusCode(),
                                    HttpStatus.valueOf(response.statusCode().value()))));
                })
                .onStatus(HttpStatusCode::is5xxServerError, response -> {
                    log.error("Server error calling weather API for city: {}", city);
                    return response.bodyToMono(String.class)
                            .flatMap(errorBody -> Mono.error(new ApiException(
                                    "Weather API server error",
                                    HttpStatus.SERVICE_UNAVAILABLE)));
                })
                .bodyToMono(WeatherResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientRequestException)
                        .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                            throw new ApiException("External API failed after retries",
                                    HttpStatus.SERVICE_UNAVAILABLE);
                        }))
                .doOnSuccess(response -> log.debug("Successfully fetched weather for city: {}", city))
                .doOnError(error -> log.error("Failed to fetch weather for city {}: {}", city, error.getMessage()));
    }
}