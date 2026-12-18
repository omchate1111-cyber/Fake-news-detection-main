package com.healthai.health.service;

import com.healthai.health.dto.MedicineRequest;
import com.healthai.health.entity.*;
import com.healthai.health.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;
import static com.healthai.health.service.Support.*;

@Service
public class MedicineService {
    private final MedicineReminderRepository repo;
    private final MedicineLogRepository logs;
    private final NotificationService notifications;
    private final ZoneId zone;

    public MedicineService(MedicineReminderRepository repo, MedicineLogRepository logs,
                           NotificationService notifications, @Value("${health.zone}") String zone) {
        this.repo = repo;
        this.logs = logs;
        this.notifications = notifications;
        this.zone = ZoneId.of(zone);
    }

    public List<MedicineReminder> list(User u) {
        return repo.findByOwnerIdOrderByCreatedAtDesc(u.getId());
    }

    private MedicineReminder lock(User u, Long id) {
        return owned(repo.lockOwned(id, u.getId()));
    }

    private void apply(MedicineReminder m, MedicineRequest r) {
        require(!r.endDate().isBefore(r.startDate()), "End date cannot precede start date");
        m.name = r.name().strip();
        m.dosage = r.dosage();
        m.instructions = r.instructions();
        m.startDate = r.startDate();
        m.endDate = r.endDate();
        m.scheduledTime = r.scheduledTime();
        m.active = r.active() == null || r.active();
    }

    @Transactional
    public MedicineReminder add(User u, MedicineRequest r) {
        MedicineReminder m = new MedicineReminder();
        m.owner = u;
        apply(m, r);
        return repo.save(m);
    }

    @Transactional
    public MedicineReminder update(User u, Long id, MedicineRequest r) {
        MedicineReminder m = lock(u, id);
        apply(m, r);
        return m;
    }

    @Transactional
    public void delete(User u, Long id) {
        repo.delete(lock(u, id));
    }

    public List<MedicineLog> history(User u) {
        return logs.findByOwnerIdOrderByCreatedAtDesc(u.getId());
    }

    private MedicineLog mark(User u, Long id, LocalDate day, String status) {
        MedicineReminder m = lock(u, id);
        LocalDateTime now = LocalDateTime.now(zone);
        require(day != null && !day.isAfter(now.toLocalDate()) && !day.isBefore(m.startDate)
                && !day.isAfter(m.endDate), "Date outside reminder schedule");
        if ("MISSED".equals(status) && day.equals(now.toLocalDate())) {
            require(!now.toLocalTime().isBefore(m.scheduledTime), "Scheduled time has not arrived");
        }
        MedicineLog log = logs.findByReminderIdAndDoseDate(id, day).orElseGet(MedicineLog::new);
        // A user may correct their own record. No treatment recommendations are generated.
        log.owner = u;
        log.reminderId = id;
        log.doseDate = day;
        log.status = status;
        return logs.save(log);
    }

    @Transactional public MedicineLog taken(User u, Long id, LocalDate day) { return mark(u, id, day, "TAKEN"); }
    @Transactional public MedicineLog missed(User u, Long id, LocalDate day) { return mark(u, id, day, "MISSED"); }

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void schedule() {
        LocalDateTime now = LocalDateTime.now(zone);
        LocalDate today = now.toLocalDate();
        // Same row locks as user updates protect the unique reminder/day record.
        for (MedicineReminder m : repo.lockActive()) {
            if (m.startDate == null || m.endDate == null || m.scheduledTime == null
                    || today.isBefore(m.startDate) || today.isAfter(m.endDate)
                    || now.toLocalTime().isBefore(m.scheduledTime)
                    || logs.findByReminderIdAndDoseDate(m.id, today).isPresent()) continue;
            MedicineLog log = new MedicineLog();
            log.owner = m.owner;
            log.reminderId = m.id;
            log.doseDate = today;
            log.status = "DUE";
            logs.save(log);
            notifications.send(m.owner, "MEDICINE", "Scheduled reminder: " + m.name);
        }
        // Missing a user confirmation is not proof that a medicine was missed.
        // Historical days without a record are not fabricated.
        logs.expireUnreported(today);
    }
}
