package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/appointments")

public class AppointmentController {
 private final AppointmentService s;public AppointmentController(AppointmentService s){this.s=s;}
 @GetMapping public Object list(@AuthenticationPrincipal User u){return s.list(u);}
 @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Object add(@AuthenticationPrincipal User u,@Valid @RequestBody AppointmentRequest r){return s.book(u,r);}
 @PutMapping("/{id}") public Object update(@AuthenticationPrincipal User u,@PathVariable Long id,@Valid @RequestBody AppointmentRequest r){return s.reschedule(u,id,r);}
 @PatchMapping("/{id}/cancel") public Object cancel(@AuthenticationPrincipal User u,@PathVariable Long id){return s.cancel(u,id);}
}
