package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/symptoms")

public class SymptomController {
 private final SymptomService s;public SymptomController(SymptomService s){this.s=s;}
 @PostMapping("/check") public Object check(@AuthenticationPrincipal User u,@Valid @RequestBody SymptomRequest r){return s.check(u,r);}
 @GetMapping("/history") public Object history(@AuthenticationPrincipal User u){return s.list(u);}
}
