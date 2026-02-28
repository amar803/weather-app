package com.example.weather.repository;

import com.example.weather.model.WeatherData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WeatherDataRepository extends JpaRepository<WeatherData, Long> {

    List<WeatherData> findByCity(String city);

    List<WeatherData> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT w FROM WeatherData w WHERE w.city = :city ORDER BY w.createdAt DESC LIMIT 1")
    WeatherData findLatestByCity(@Param("city") String city);

    @Query("SELECT AVG(w.temperature) FROM WeatherData w WHERE w.city = :city")
    Double findAverageTemperatureByCity(@Param("city") String city);

    @Query("SELECT COUNT(w) FROM WeatherData w WHERE w.createdAt >= :since")
    long countRecentRecords(@Param("since") LocalDateTime since);
}