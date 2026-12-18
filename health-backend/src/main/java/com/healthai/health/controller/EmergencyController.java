package com.healthai.health.controller;

import com.healthai.health.dto.EmergencyRequest;
import com.healthai.health.entity.User;
import com.healthai.health.service.EmergencyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/emergency")
public class EmergencyController {
    private final EmergencyService service;

    public EmergencyController(EmergencyService service) {
        this.service = service;
    }

    @PostMapping("/sos")
    public Object sos(@AuthenticationPrincipal User user, @Valid @RequestBody EmergencyRequest request) {
        return service.record(user, request);
    }

    @GetMapping("/history")
    public Object history(@AuthenticationPrincipal User user) {
        return service.list(user);
    }

    @DeleteMapping("/history/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        service.delete(user, id);
    }

    @GetMapping("/contact")
    public Object contact(@AuthenticationPrincipal User user) {
        return Map.of("name", Objects.toString(user.emergencyContactName, ""),
                "phone", Objects.toString(user.emergencyContactPhone, ""),
                "delivery", "NOT_CONFIGURED");
    }
}
