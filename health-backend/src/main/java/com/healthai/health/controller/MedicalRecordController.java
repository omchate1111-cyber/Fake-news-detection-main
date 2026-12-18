package com.healthai.health.controller;
import com.healthai.health.entity.User;
import com.healthai.health.service.*;
import com.healthai.health.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.time.*;

@RestController @RequestMapping("/api/medical-records")

public class MedicalRecordController {
 private final MedicalRecordService s;public MedicalRecordController(MedicalRecordService s){this.s=s;}
 @GetMapping public Object list(@AuthenticationPrincipal User u,@RequestParam(required=false) String q,@RequestParam(required=false) String category){return s.list(u,q,category);}
 @GetMapping("/{id}") public Object get(@AuthenticationPrincipal User u,@PathVariable Long id){return MedicalRecordResponse.from(s.get(u,id));}
 @PostMapping(consumes="multipart/form-data") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Object add(@AuthenticationPrincipal User u,@RequestParam String title,@RequestParam String category,@RequestParam("file") org.springframework.web.multipart.MultipartFile file)throws java.io.IOException{return MedicalRecordResponse.from(s.add(u,title,category,file));}
 @PutMapping("/{id}") public Object update(@AuthenticationPrincipal User u,@PathVariable Long id,@Valid @RequestBody MedicalRecordRequest d){return MedicalRecordResponse.from(s.update(u,id,d));}
 @GetMapping("/{id}/download") public org.springframework.http.ResponseEntity<byte[]> download(@AuthenticationPrincipal User u,@PathVariable Long id){
  var r=s.get(u,id);return org.springframework.http.ResponseEntity.ok().header("Content-Disposition","attachment; filename=\""+r.fileName+"\"").header("X-Content-Type-Options","nosniff").header("Cache-Control","no-store").contentType(org.springframework.http.MediaType.parseMediaType(r.contentType)).body(r.content);}
 @DeleteMapping("/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal User u,@PathVariable Long id){s.delete(u,id);}
}
