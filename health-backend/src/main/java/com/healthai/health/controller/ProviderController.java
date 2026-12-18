package com.healthai.health.controller;

import com.healthai.health.entity.User;
import com.healthai.health.service.AppointmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/provider")
public class ProviderController {
    private final AppointmentService service;

    public ProviderController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public Object me(@AuthenticationPrincipal User user) {
        return service.providerMe(user);
    }

    @GetMapping("/appointments")
    public Object appointments(@AuthenticationPrincipal User user) {
        return service.providerAppointments(user);
    }

    @PatchMapping("/appointments/{id}/confirm")
    public Object confirm(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return service.decide(user, id, true);
    }

    @PatchMapping("/appointments/{id}/decline")
    public Object decline(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return service.decide(user, id, false);
    }
}
