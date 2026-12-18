package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record MedicineRequest(@NotBlank @Size(max=120) String name,@NotBlank @Size(max=120) String dosage,
 @Size(max=255) String instructions,@NotNull LocalDate startDate,@NotNull LocalDate endDate,@NotNull LocalTime scheduledTime,Boolean active) {}
