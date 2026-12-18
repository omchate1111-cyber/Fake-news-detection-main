package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/dashboard")

public class DashboardController {
 private final DashboardService s;public DashboardController(DashboardService s){this.s=s;}
 @GetMapping public Object getDashboard(@AuthenticationPrincipal User u){return s.getDashboard(u);}
}
