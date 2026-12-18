package com.healthai.health.repository;
import com.healthai.health.entity.WearableDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface WearableDeviceRepository extends JpaRepository<WearableDevice,Long> {
 Optional<WearableDevice> findByIdAndOwnerId(Long id,Long ownerId);
 List<WearableDevice> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 long countByOwnerId(Long ownerId);
 
}
