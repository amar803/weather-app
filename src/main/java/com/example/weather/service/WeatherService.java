package com.example.weather.service;

import com.example.weather.model.WeatherData;
import com.example.weather.model.WeatherResponse;
import reactor.core.publisher.Mono;

public interface WeatherService {
    WeatherData getWeatherForCity(String city);
    WeatherData fetchAndSaveWeatherData(String city);
    Mono<WeatherResponse> fetchWeatherReactive(String city);
    Mono<WeatherData> saveWeatherData(WeatherResponse response);

}