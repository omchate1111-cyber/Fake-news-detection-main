package com.healthai.health.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "appointments", indexes = @Index(columnList = "user_id"))
public class Appointment extends OwnedEntity {
    public Long doctorId;
    public String doctorName;
    public LocalDateTime scheduledAt;
    public String reason;
    public String status;

    // Existing Phase 2 demo appointments have null in these new columns.
    // Only providerBooking=true rows can be accessed from the provider portal.
    public Boolean providerBooking;
    public Boolean testProvider;

    @Column(unique = true)
    @JsonIgnore
    public String slotKey;
}
