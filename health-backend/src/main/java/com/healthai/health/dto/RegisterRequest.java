package com.healthai.health.dto;
import jakarta.validation.constraints.*;
public record RegisterRequest(@NotBlank @Size(max=120) String name,@NotBlank @Email @Size(max=190) String email,
 @NotBlank @Size(min=8,max=72) String password,@NotBlank @Size(max=30) String phone,
 @Min(0) @Max(130) Integer age,@Size(max=10) String bloodGroup,@Size(max=255) String allergies,@Size(max=255) String conditions) {}
