package com.healthai.health.repository;
import com.healthai.health.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface NotificationRepository extends JpaRepository<Notification,Long> {
 Optional<Notification> findByIdAndOwnerId(Long id,Long ownerId);
 List<Notification> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
 long countByOwnerId(Long ownerId);
 
}
