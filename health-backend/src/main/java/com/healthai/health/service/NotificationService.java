package com.healthai.health.service;
import com.healthai.health.entity.*;
import com.healthai.health.repository.*;
import com.healthai.health.dto.*;
import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.healthai.health.service.Support.*;

@Service
public class NotificationService {
 private final NotificationRepository repo;public NotificationService(NotificationRepository repo){this.repo=repo;}
 public void send(User u,String type,String message){Notification n=new Notification();n.owner=u;n.type=type;n.message=message;repo.save(n);}
 public List<Notification> list(User u){return repo.findByOwnerIdOrderByCreatedAtDesc(u.getId());}
 @Transactional public Notification read(User u,Long id){var n=owned(repo.findByIdAndOwnerId(id,u.getId()));n.readStatus=true;return n;}
 @Transactional public void readAll(User u){list(u).forEach(n->n.readStatus=true);}
}
