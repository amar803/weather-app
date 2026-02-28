package com.example.weather.service;

import com.example.weather.client.WeatherApiClient;
import com.example.weather.model.WeatherData;
import com.example.weather.model.WeatherResponse;
import com.example.weather.repository.WeatherDataRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;

@Service
@Slf4j
public class WeatherServiceImpl implements WeatherService {

    private final WeatherApiClient weatherApiClient;
    private final WeatherDataRepository weatherDataRepository;

    // Metrics
    private final Counter weatherRequestCounter;
    private final Timer weatherApiTimer;
    private final DistributionSummary temperatureSummary;
    private final Counter weatherErrorCounter;



    public WeatherServiceImpl(
            WeatherApiClient weatherApiClient,
            WeatherDataRepository weatherDataRepository,
            MeterRegistry meterRegistry) {
        this.weatherApiClient = weatherApiClient;
        this.weatherDataRepository = weatherDataRepository;

        // Initialize custom metrics
        this.weatherRequestCounter = Counter.builder("weather.requests.total")
                .description("Total weather API requests")
                .tag("service", "weather-service")
                .register(meterRegistry);

        this.weatherApiTimer = Timer.builder("weather.api.duration")
                .description("Weather API call duration")
                .publishPercentiles(0.5, 0.95, 0.99)
                .publishPercentileHistogram()
                .sla(Duration.ofMillis(50), Duration.ofMillis(100), Duration.ofMillis(500))
                .register(meterRegistry);

        this.temperatureSummary = DistributionSummary.builder("weather.temperature")
                .description("Temperature distribution")
                .baseUnit("celsius")
                .publishPercentiles(0.5, 0.95)
                .register(meterRegistry);

        this.weatherErrorCounter = Counter.builder("weather.errors.total")
                .description("Total weather API errors")
                .tag("service", "weather-service")
                .register(meterRegistry);
    }

    @Override
    @Cacheable(value = "weather", key = "#city", unless = "#result == null")
    public WeatherData getWeatherForCity(String city) {
        log.info("Fetching weather for city: {}", city);
        weatherRequestCounter.increment();
        return weatherDataRepository.findLatestByCity(city);
    }

    @Override
    @Transactional
    @CircuitBreaker(name = "weatherApi", fallbackMethod = "fallbackFetchAndSave")
    public WeatherData fetchAndSaveWeatherData(String city) {
        log.info("Fetching fresh weather data for city: {}", city);

        return weatherApiTimer.record(() -> {
            try {
                WeatherData data = fetchWeatherReactive(city)
                        .flatMap(this::saveWeatherData)
                        .block();

                if (data != null && data.getTemperature() != null) {
                    temperatureSummary.record(data.getTemperature());
                }

                return data;
            } catch (Exception e) {
                weatherErrorCounter.increment();
                log.error("Failed to fetch weather for {}: {}", city, e.getMessage());
                throw e;
            }
        });
    }

    @Override
    public Mono<WeatherResponse> fetchWeatherReactive(String city) {
        log.debug("Reactive fetch for city: {}", city);
        long startTime = System.currentTimeMillis();

        return weatherApiClient.getWeather(city)
                .doOnNext(response -> {
                    long responseTime = System.currentTimeMillis() - startTime;
                    log.info("Weather API response time for {}: {}ms", city, responseTime);
                })
                .transformDeferred(CircuitBreakerOperator.of(io.github.resilience4j.circuitbreaker.CircuitBreaker.ofDefaults("weatherApi")))
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(error -> {
                    log.error("Error in reactive fetch for {}: {}", city, error.getMessage());
                    weatherErrorCounter.increment();
                });
    }

    @Override
    public Mono<WeatherData> saveWeatherData(WeatherResponse response) {
        return Mono.fromCallable(() -> {
            WeatherData weatherData = mapToEntity(response);
            weatherData.setApiResponseTime(0L);
            WeatherData saved = weatherDataRepository.save(weatherData);
            log.debug("Saved weather data for city: {}", saved.getCity());
            return saved;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<WeatherData> getFallbackWeatherData(String city) {
        return Mono.fromCallable(() -> {
            WeatherData lastKnownData = weatherDataRepository.findLatestByCity(city);
            if (lastKnownData != null) {
                log.info("Returning cached data for city: {}", city);
                return lastKnownData;
            }

            WeatherData fallbackData = new WeatherData();
            fallbackData.setCity(city);
            fallbackData.setCountry("Unknown");
            fallbackData.setTemperature(0.0);
            fallbackData.setHumidity(0);
            fallbackData.setWeatherDescription("Service Unavailable - Fallback Data");
            log.warn("Using fallback data for city: {}", city);
            return fallbackData;
        }).subscribeOn(Schedulers.boundedElastic());
    }
    private void incrementErrorCounter() {
        if (weatherErrorCounter != null) {
            weatherErrorCounter.increment();
        } else {
            log.warn("weatherErrorCounter is null! Check MeterRegistry configuration.");
        }
    }

    private WeatherData fallbackFetchAndSave(String city, Exception e) {
        log.error("Fallback called for city: {} due to: {}", city, e.getMessage());

        // Use the safety method
        incrementErrorCounter();

        // Avoid blocking if possible, but if you must:
        try {
            return getFallbackWeatherData(city).block(Duration.ofSeconds(2));
        } catch (Exception ex) {
            log.error("Total system failure: Fallback also failed for {}", city);
            return null;
        }
    }
    private WeatherData mapToEntity(WeatherResponse response) {
        WeatherData weatherData = new WeatherData();
        weatherData.setCity(response.getName());
        weatherData.setCountry(response.getSys() != null ? response.getSys().getCountry() : "Unknown");
        weatherData.setTemperature(response.getMain() != null ? response.getMain().getTemp() : null);
        weatherData.setHumidity(response.getMain() != null ? response.getMain().getHumidity() : null);
        weatherData.setPressure(response.getMain() != null ? response.getMain().getPressure() : null);
        weatherData.setWeatherDescription(response.getWeather() != null && !response.getWeather().isEmpty()
                ? response.getWeather().get(0).getDescription() : null);
        weatherData.setWindSpeed(response.getWind() != null ? response.getWind().getSpeed() : null);
        return weatherData;
    }
}