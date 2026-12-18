package com.healthai.health.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record MetricRequest(
        @NotBlank @Pattern(regexp = "HEART_RATE|STEPS|SLEEP|SPO2|ACTIVITY") String metricType,
        @NotNull @PositiveOrZero Double metricValue,
        @NotNull @PastOrPresent Instant measuredAt,
        @Pattern(regexp = "MANUAL|BROWSER_BLE") String source,
        @Size(max = 100) String deviceName) {}
