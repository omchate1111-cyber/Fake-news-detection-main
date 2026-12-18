package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record MedicalRecordRequest(@NotBlank @Size(max=160) String title,@NotBlank @Size(max=40) String category) {}
