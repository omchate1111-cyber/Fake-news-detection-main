package com.healthai.health.repository;
import com.healthai.health.entity.HealthMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface HealthMetricRepository extends JpaRepository<HealthMetric,Long> {
 Optional<HealthMetric> findByIdAndOwnerId(Long id,Long ownerId);
 List<HealthMetric> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 long countByOwnerId(Long ownerId);
 List<HealthMetric> findByOwnerIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(Long owner,java.time.Instant from,java.time.Instant to);
}
