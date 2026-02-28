package com.example.weather.controller;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController implements HealthIndicator {

    @Override
    public Health health() {
        return checkAllSystems().getStatusCode().is2xxSuccessful()
                ? Health.up().withDetails(getHealthDetails()).build()
                : Health.down().withDetails(getHealthDetails()).build();
    }

    @GetMapping("/detailed")
    public ResponseEntity<Map<String, Object>> detailedHealth() {
        Map<String, Object> healthDetails = getHealthDetails();
        return ResponseEntity.ok(healthDetails);
    }

    private Map<String, Object> getHealthDetails() {
        Map<String, Object> details = new HashMap<>();

        RuntimeMXBean runtimeMXBean = ManagementFactory.getRuntimeMXBean();
        details.put("jvmUptime", runtimeMXBean.getUptime() + " ms");
        details.put("jvmVendor", runtimeMXBean.getVmVendor());
        details.put("jvmVersion", runtimeMXBean.getVmVersion());

        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
        details.put("heapMemoryUsage", memoryMXBean.getHeapMemoryUsage().getUsed() / (1024 * 1024) + " MB");
        details.put("nonHeapMemoryUsage", memoryMXBean.getNonHeapMemoryUsage().getUsed() / (1024 * 1024) + " MB");

        details.put("availableProcessors", Runtime.getRuntime().availableProcessors());
        details.put("freeMemory", Runtime.getRuntime().freeMemory() / (1024 * 1024) + " MB");
        details.put("totalMemory", Runtime.getRuntime().totalMemory() / (1024 * 1024) + " MB");
        details.put("maxMemory", Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MB");

        return details;
    }

    private ResponseEntity<Map<String, Object>> checkAllSystems() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "UP");
        status.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(status);
    }
}