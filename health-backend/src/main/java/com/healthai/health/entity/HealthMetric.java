package com.healthai.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "health_metrics", indexes = @Index(columnList = "user_id"))
public class HealthMetric extends OwnedEntity {
    public String metricType;
    public double metricValue;
    public String unit;
    public Instant measuredAt;
    public String source;
    @Column(length = 100)
    public String deviceName;
}
