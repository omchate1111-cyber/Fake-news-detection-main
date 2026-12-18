package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/doctors")

public class DoctorController {
 private final AppointmentService s;public DoctorController(AppointmentService s){this.s=s;}
 @GetMapping public Object list(@RequestParam(required=false) String q){return s.doctors(q);}
}
