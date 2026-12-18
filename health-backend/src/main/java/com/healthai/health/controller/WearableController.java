package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/wearables")

public class WearableController {
 private final WearableService s;public WearableController(WearableService s){this.s=s;}
 @GetMapping public Object list(@AuthenticationPrincipal User u){return s.devices(u);}
 @PostMapping public Object add(@AuthenticationPrincipal User u,@Valid @RequestBody DeviceRequest r){return s.register(u,r);}
 @DeleteMapping("/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void remove(@AuthenticationPrincipal User u,@PathVariable Long id){s.remove(u,id);}
 @PostMapping("/metrics") public Object metric(@AuthenticationPrincipal User u,@Valid @RequestBody MetricRequest r){return s.metric(u,r);}
 @DeleteMapping("/metrics/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void deleteMetric(@AuthenticationPrincipal User u,@PathVariable Long id){s.deleteMetric(u,id);}
 @GetMapping("/metrics") public Object history(@AuthenticationPrincipal User u,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) Instant from,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) Instant to){return s.history(u,from,to);}
}
