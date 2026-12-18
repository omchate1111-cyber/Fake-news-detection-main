package com.healthai.health.controller;
import com.healthai.health.dto.*;
import com.healthai.health.entity.User;
import com.healthai.health.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/profile")
public class ProfileController {
 private final UserService service;public ProfileController(UserService service){this.service=service;}
 @GetMapping public UserProfileResponse getProfile(@AuthenticationPrincipal User u){return service.getProfile(u.getEmail());}
 @PutMapping public UserProfileResponse update(@AuthenticationPrincipal User u,@Valid @RequestBody UpdateProfileRequest r){return service.update(u,r);}
}
