package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/medicine-reminders")

public class MedicineController {
 private final MedicineService s;public MedicineController(MedicineService s){this.s=s;}
 @GetMapping public Object list(@AuthenticationPrincipal User u){return s.list(u);}
 @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Object add(@AuthenticationPrincipal User u,@Valid @RequestBody MedicineRequest r){return s.add(u,r);}
 @PutMapping("/{id}") public Object update(@AuthenticationPrincipal User u,@PathVariable Long id,@Valid @RequestBody MedicineRequest r){return s.update(u,id,r);}
 @DeleteMapping("/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal User u,@PathVariable Long id){s.delete(u,id);}
 @PostMapping("/{id}/taken") public Object taken(@AuthenticationPrincipal User u,@PathVariable Long id,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date){return s.taken(u,id,date);}
 @PostMapping("/{id}/missed") public Object missed(@AuthenticationPrincipal User u,@PathVariable Long id,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date){return s.missed(u,id,date);}
 @GetMapping("/history") public Object history(@AuthenticationPrincipal User u){return s.history(u);}
}
