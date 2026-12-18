package com.healthai.health.repository;
import com.healthai.health.entity.EmergencyEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EmergencyEventRepository extends JpaRepository<EmergencyEvent,Long> {
 Optional<EmergencyEvent> findByIdAndOwnerId(Long id,Long ownerId);
 List<EmergencyEvent> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 long countByOwnerId(Long ownerId);
 
}
