package com.healthai.health.service;

import com.healthai.health.entity.User;
import com.healthai.health.repository.AppointmentRepository;
import com.healthai.health.repository.MedicineLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {
    private final WearableService wearable;
    private final MedicineLogRepository logs;
    private final AppointmentRepository appointments;
    private final ZoneId zone;

    public AnalyticsService(WearableService wearable, MedicineLogRepository logs,
                            AppointmentRepository appointments, @Value("${health.zone}") String zone) {
        this.wearable = wearable;
        this.logs = logs;
        this.appointments = appointments;
        this.zone = ZoneId.of(zone);
    }

    @Transactional(readOnly = true)
    public Object summary(User user, Instant from, Instant to) {
        var measurements = wearable.history(user, from, to);
        var startDay = from.atZone(zone).toLocalDate();
        var endDay = to.atZone(zone).toLocalDate();
        var doses = logs.findByOwnerIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(l -> l.doseDate != null && !l.doseDate.isBefore(startDay) && !l.doseDate.isAfter(endDay))
                .toList();
        long taken = doses.stream().filter(l -> "TAKEN".equals(l.status)).count();
        long missed = doses.stream().filter(l -> "MISSED".equals(l.status)).count();
        long unreported = doses.stream().filter(l -> ("DUE".equals(l.status) || "UNREPORTED".equals(l.status))).count();
        var appts = appointments.findByOwnerIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(a -> a.scheduledAt != null && !a.scheduledAt.toLocalDate().isBefore(startDay)
                        && !a.scheduledAt.toLocalDate().isAfter(endDay))
                .toList();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String status : List.of("PENDING", "CONFIRMED", "DECLINED", "CANCELLED", "DEMO_BOOKED")) {
            counts.put(status, appts.stream().filter(a -> status.equals(a.status)).count());
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("measurements", measurements);
        result.put("taken", taken);
        result.put("missed", missed);
        result.put("unreported", unreported);
        result.put("adherencePercent", taken + missed == 0 ? null : 100.0 * taken / (taken + missed));
        result.put("appointmentCount", appts.size());
        result.put("appointmentStatusCounts", counts);
        result.put("appointments", appts);
        return result;
    }
}
