package com.healthai.health.repository;
import com.healthai.health.entity.SymptomCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SymptomCheckRepository extends JpaRepository<SymptomCheck,Long> {
 Optional<SymptomCheck> findByIdAndOwnerId(Long id,Long ownerId);
 List<SymptomCheck> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 long countByOwnerId(Long ownerId);
 
}
