package com.healthai.health.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record UpdateProfileRequest(@Size(min=1,max=120) String name,@Size(min=1,max=30) String phone,
 @Min(0) @Max(130) Integer age,@PastOrPresent LocalDate dateOfBirth,@Size(max=10) String bloodGroup,
 @Size(max=255) String allergies,@Size(max=255) String conditions,@Size(max=120) String emergencyContactName,
 @Size(max=30) String emergencyContactPhone) {}
