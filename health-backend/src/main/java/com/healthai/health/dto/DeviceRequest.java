package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record DeviceRequest(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=100) String provider) {}
