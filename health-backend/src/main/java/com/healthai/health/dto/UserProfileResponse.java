package com.healthai.health.dto;
import java.time.LocalDate;
public record UserProfileResponse(String name,String email,String phone,String bloodGroup,String allergies,String conditions,Integer age,LocalDate dateOfBirth,String emergencyContactName,String emergencyContactPhone) {}
