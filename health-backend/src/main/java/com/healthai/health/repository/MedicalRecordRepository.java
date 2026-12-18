package com.healthai.health.repository;
import com.healthai.health.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord,Long> {
 Optional<MedicalRecord> findByIdAndOwnerId(Long id,Long ownerId);
 List<MedicalRecord> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 @org.springframework.data.jpa.repository.Query("select new com.healthai.health.dto.MedicalRecordResponse(r.id,r.title,r.category,r.fileName,r.contentType,r.size,r.createdAt) from MedicalRecord r where r.owner.id=:ownerId order by r.createdAt desc")
 List<com.healthai.health.dto.MedicalRecordResponse> metadata(@org.springframework.data.repository.query.Param("ownerId") Long ownerId);
 long countByOwnerId(Long ownerId);
 
}
