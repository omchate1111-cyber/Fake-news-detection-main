package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/notifications")

public class NotificationController {
 private final NotificationService s;public NotificationController(NotificationService s){this.s=s;}
 @GetMapping public Object list(@AuthenticationPrincipal User u){return s.list(u);}
 @PatchMapping("/{id}/read") public Object read(@AuthenticationPrincipal User u,@PathVariable Long id){return s.read(u,id);}
 @PatchMapping("/read-all") public ApiResponse all(@AuthenticationPrincipal User u){s.readAll(u);return new ApiResponse(true,"Notifications marked read");}
}
