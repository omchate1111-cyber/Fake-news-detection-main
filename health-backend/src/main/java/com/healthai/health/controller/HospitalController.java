package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/hospitals")

public class HospitalController {
 private final HospitalService s;public HospitalController(HospitalService s){this.s=s;}
 @GetMapping("/search") public Object search(@RequestParam String q,@RequestParam(required=false) Double lat,@RequestParam(required=false) Double lng){return s.search(q,lat,lng);}
}
