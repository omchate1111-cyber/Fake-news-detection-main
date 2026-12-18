package com.healthai.health.repository;

import com.healthai.health.entity.MedicineLog;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MedicineLogRepository extends JpaRepository<MedicineLog, Long> {
    Optional<MedicineLog> findByIdAndOwnerId(Long id, Long ownerId);
    List<MedicineLog> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    long countByOwnerId(Long ownerId);
    Optional<MedicineLog> findByReminderIdAndDoseDate(Long id, LocalDate day);

    @Modifying(flushAutomatically = true)
    @Query("update MedicineLog l set l.status='UNREPORTED' where l.status='DUE' and l.doseDate < :today")
    int expireUnreported(@Param("today") LocalDate today);
}
