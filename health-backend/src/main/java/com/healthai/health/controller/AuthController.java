package com.healthai.health.controller;
import com.healthai.health.dto.*;
import com.healthai.health.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final UserService service;public AuthController(UserService service){this.service=service;}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public ApiResponse register(@Valid @RequestBody RegisterRequest r){return service.registerUser(r);}
 @PostMapping("/login") public LoginResponse login(@Valid @RequestBody LoginRequest r){return service.loginUser(r);}
 @PostMapping("/logout") public ApiResponse logout(){return new ApiResponse(true,"Remove the local token; it expires after one hour");}
}
