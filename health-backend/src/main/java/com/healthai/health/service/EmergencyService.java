package com.healthai.health.service;

import com.healthai.health.dto.EmergencyRequest;
import com.healthai.health.entity.EmergencyEvent;
import com.healthai.health.entity.User;
import com.healthai.health.repository.EmergencyEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import static com.healthai.health.service.Support.owned;
import static com.healthai.health.service.Support.require;

@Service
public class EmergencyService {
    private final EmergencyEventRepository repo;

    public EmergencyService(EmergencyEventRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<EmergencyEvent> list(User user) {
        return repo.findByOwnerIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional
    public EmergencyEvent record(User user, EmergencyRequest request) {
        // Old API callers may omit the purpose. Nothing sends or dispatches external help.
        String purpose = request.purpose() == null ? "PERSONAL_LOG" : request.purpose();
        require("DRILL".equals(purpose) || "PERSONAL_LOG".equals(purpose), "Invalid record purpose");
        require((request.latitude() == null) == (request.longitude() == null),
                "Provide both coordinates or neither");
        if (request.latitude() != null) {
            require(!"DRILL".equals(purpose), "Practice records must not contain coordinates");
            require(Double.isFinite(request.latitude()) && Double.isFinite(request.longitude())
                    && Math.abs(request.latitude()) <= 90 && Math.abs(request.longitude()) <= 180,
                    "Invalid coordinates");
        }
        EmergencyEvent event = new EmergencyEvent();
        event.owner = user;
        event.purpose = purpose;
        event.latitude = request.latitude();
        event.longitude = request.longitude();
        event.status = "RECORDED_NOT_SENT";
        return repo.save(event);
    }

    @Transactional
    public void delete(User user, Long id) {
        EmergencyEvent event = owned(repo.findByIdAndOwnerId(id, user.getId()));
        repo.delete(event);
    }
}
