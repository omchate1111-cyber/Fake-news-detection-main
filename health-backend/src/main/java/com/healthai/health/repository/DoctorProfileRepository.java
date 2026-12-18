package com.healthai.health.repository;

import com.healthai.health.entity.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    List<DoctorProfile> findByActiveTrueOrderByDisplayNameAsc();
    Optional<DoctorProfile> findByIdAndActiveTrue(Long id);
    Optional<DoctorProfile> findByAccount_IdAndActiveTrue(Long accountId);
}
