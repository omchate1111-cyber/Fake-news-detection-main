package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record SymptomRequest(@NotBlank @Size(max=2000) String symptoms,@NotBlank @Size(max=100) String duration,@NotBlank @Pattern(regexp="MILD|MODERATE|SEVERE") String severity,boolean consentToExternalProcessing) {}
