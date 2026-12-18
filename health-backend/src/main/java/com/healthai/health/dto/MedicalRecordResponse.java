package com.healthai.health.dto;
import java.time.Instant;
import com.healthai.health.entity.MedicalRecord;
public record MedicalRecordResponse(Long id,String title,String category,String fileName,String contentType,long size,Instant createdAt) {
 public static MedicalRecordResponse from(MedicalRecord r){return new MedicalRecordResponse(r.id,r.title,r.category,r.fileName,r.contentType,r.size,r.createdAt);}
}
