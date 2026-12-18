package com.healthai.health.repository;

import com.healthai.health.entity.Appointment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByIdAndOwnerId(Long id, Long ownerId);
    List<Appointment> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    long countByOwnerId(Long ownerId);
    boolean existsBySlotKey(String key);

    List<Appointment> findByDoctorIdAndProviderBookingTrueOrderByScheduledAtDesc(Long doctorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id and a.owner.id = :ownerId")
    Optional<Appointment> lockPatientAppointment(@Param("id") Long id, @Param("ownerId") Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id and a.doctorId = :doctorId and a.providerBooking = true")
    Optional<Appointment> lockProviderAppointment(@Param("id") Long id, @Param("doctorId") Long doctorId);
}
