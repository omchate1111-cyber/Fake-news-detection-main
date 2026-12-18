package com.healthai.health.repository;

import com.healthai.health.entity.MedicineReminder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MedicineReminderRepository extends JpaRepository<MedicineReminder, Long> {
    Optional<MedicineReminder> findByIdAndOwnerId(Long id, Long ownerId);
    List<MedicineReminder> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    long countByOwnerId(Long ownerId);
    List<MedicineReminder> findByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MedicineReminder m where m.id=:id and m.owner.id=:ownerId")
    Optional<MedicineReminder> lockOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MedicineReminder m where m.active=true order by m.id")
    List<MedicineReminder> lockActive();
}
