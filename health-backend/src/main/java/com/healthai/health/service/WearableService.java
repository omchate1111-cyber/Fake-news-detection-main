package com.healthai.health.service;

import com.healthai.health.dto.DeviceRequest;
import com.healthai.health.dto.MetricRequest;
import com.healthai.health.entity.HealthMetric;
import com.healthai.health.entity.User;
import com.healthai.health.entity.WearableDevice;
import com.healthai.health.repository.HealthMetricRepository;
import com.healthai.health.repository.WearableDeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import static com.healthai.health.service.Support.*;

@Service
public class WearableService {
    private final HealthMetricRepository metrics;
    private final WearableDeviceRepository devices;

    public WearableService(HealthMetricRepository metrics, WearableDeviceRepository devices) {
        this.metrics = metrics;
        this.devices = devices;
    }

    @Transactional(readOnly = true)
    public List<WearableDevice> devices(User user) {
        return devices.findByOwnerIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional
    public WearableDevice register(User user, DeviceRequest request) {
        WearableDevice device = new WearableDevice();
        device.owner = user;
        device.name = request.name().strip();
        device.provider = request.provider().strip();
        device.status = "REGISTERED_NOT_CONNECTED";
        return devices.save(device);
    }

    @Transactional
    public void remove(User user, Long id) {
        devices.delete(owned(devices.findByIdAndOwnerId(id, user.getId())));
    }

    @Transactional
    public HealthMetric metric(User user, MetricRequest request) {
        double value = request.metricValue();
        require(Double.isFinite(value) && value >= 0, "Invalid numeric value");
        require(!request.measuredAt().isAfter(Instant.now()), "Measurement time cannot be in the future");
        boolean bluetooth = "BROWSER_BLE".equals(request.source());
        require(!bluetooth || "HEART_RATE".equals(request.metricType()), "Browser BLE only supports heart rate");
        // These are data format checks, not clinical ranges or health interpretations.
        String unit = switch (request.metricType()) {
            case "HEART_RATE" -> {
                require(value <= 65535 && value == Math.rint(value), "Enter a whole heart-rate reading");
                if (bluetooth) require(value > 0, "A positive sensor reading is required");
                yield "bpm";
            }
            case "STEPS" -> {
                require(value <= 1_000_000 && value == Math.rint(value), "Enter a whole step count");
                yield "steps";
            }
            case "SPO2" -> {
                require(value <= 100, "Percentage must be 0–100");
                yield "%";
            }
            case "SLEEP", "ACTIVITY" -> {
                require(value <= 1440, "Enter minutes within one day");
                yield "minutes";
            }
            default -> throw new IllegalArgumentException("Invalid measurement type");
        };
        HealthMetric metric = new HealthMetric();
        metric.owner = user;
        metric.metricType = request.metricType();
        metric.metricValue = value;
        metric.unit = unit;
        metric.measuredAt = request.measuredAt();
        // The server cannot attest physical hardware from a client-supplied HTTP request.
        metric.source = bluetooth ? "BROWSER_BLE_REPORTED" : "MANUAL";
        metric.deviceName = bluetooth ? request.deviceName() : null;
        return metrics.save(metric);
    }

    @Transactional(readOnly = true)
    public List<HealthMetric> history(User user, Instant from, Instant to) {
        require(from != null && to != null && !from.isAfter(to)
                && Duration.between(from, to).compareTo(Duration.ofDays(367)) <= 0,
                "Choose a valid date range of at most one year");
        return metrics.findByOwnerIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(user.getId(), from, to);
    }

    @Transactional
    public void deleteMetric(User user, Long id) {
        metrics.delete(owned(metrics.findByIdAndOwnerId(id, user.getId())));
    }
}
