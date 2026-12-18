package com.healthai.health.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "emergency_events", indexes = @Index(columnList = "user_id"))
public class EmergencyEvent extends OwnedEntity {
    public Double latitude;
    public Double longitude;
    public String status;

    // Nullable to retain old Phase 2 records; new events are labelled explicitly.
    @Column(length = 30)
    public String purpose;
}
