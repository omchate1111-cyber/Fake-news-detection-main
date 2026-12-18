package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record AppointmentRequest(@NotNull Long doctorId,@NotNull LocalDateTime scheduledAt,@Size(max=255) String reason) {}
