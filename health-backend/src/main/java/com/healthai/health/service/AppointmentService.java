package com.healthai.health.service;

import com.healthai.health.dto.AppointmentRequest;
import com.healthai.health.entity.Appointment;
import com.healthai.health.entity.DoctorProfile;
import com.healthai.health.entity.User;
import com.healthai.health.repository.AppointmentRepository;
import com.healthai.health.repository.DoctorProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static com.healthai.health.service.Support.owned;
import static com.healthai.health.service.Support.require;

@Service
public class AppointmentService {

    public record Doctor(Long id, String name, String specialization, String hospital, boolean demo) {}
    public record ProviderAppointment(Long id, String patientName, LocalDateTime scheduledAt,
                                      String status, String reason, boolean testProvider) {}

    private final AppointmentRepository repo;
    private final DoctorProfileRepository doctors;
    private final NotificationService notifications;
    private final ZoneId zone;

    public AppointmentService(AppointmentRepository repo, DoctorProfileRepository doctors,
                              NotificationService notifications,
                              @Value("${health.zone}") String zone) {
        this.repo = repo;
        this.doctors = doctors;
        this.notifications = notifications;
        this.zone = ZoneId.of(zone);
    }

    private static Doctor view(DoctorProfile d) {
        return new Doctor(d.id, d.displayName, d.specialization, d.hospital, d.testAccount);
    }

    @Transactional(readOnly = true)
    public List<Doctor> doctors(String q) {
        require(q == null || q.length() <= 200, "Search must be 200 characters or fewer");
        String filter = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        return doctors.findByActiveTrueOrderByDisplayNameAsc().stream()
                .filter(d -> (d.displayName + " " + d.specialization + " " + d.hospital)
                        .toLowerCase(Locale.ROOT).contains(filter))
                .map(AppointmentService::view)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Appointment> list(User user) {
        return repo.findByOwnerIdOrderByCreatedAtDesc(user.getId());
    }

    private boolean active(Appointment a) {
        return Boolean.TRUE.equals(a.providerBooking)
                && ("PENDING".equals(a.status) || "CONFIRMED".equals(a.status));
    }

    private void apply(User user, Appointment a, AppointmentRequest r) {
        DoctorProfile d = owned(doctors.findByIdAndActiveTrue(r.doctorId()));
        require(!Objects.equals(d.account.getId(), user.getId()), "Choose another provider account");
        require(r.scheduledAt().isAfter(LocalDateTime.now(zone)), "Appointment must be in the future");
        require(r.scheduledAt().getMinute() % 30 == 0 && r.scheduledAt().getSecond() == 0
                && r.scheduledAt().getNano() == 0, "Choose a 30-minute slot");

        // Namespace new slots so old demo doctor IDs cannot collide with actual account IDs.
        String key = "provider:" + d.id + ":" + r.scheduledAt();
        if (!key.equals(a.slotKey) && repo.existsBySlotKey(key)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot already requested or confirmed");
        }
        a.doctorId = d.id;
        a.doctorName = d.displayName;
        a.scheduledAt = r.scheduledAt();
        a.reason = r.reason();
        a.slotKey = key;
        a.providerBooking = true;
        a.testProvider = d.testAccount;
        a.status = "PENDING";
    }

    @Transactional
    public Appointment book(User user, AppointmentRequest r) {
        Appointment a = new Appointment();
        a.owner = user;
        apply(user, a, r);
        // Unique slot_key also prevents concurrent double-booking across patients.
        repo.saveAndFlush(a);
        notifications.send(user, "APPOINTMENT", "Appointment request saved; waiting for provider confirmation.");
        return a;
    }

    @Transactional
    public Appointment reschedule(User user, Long id, AppointmentRequest r) {
        Appointment a = owned(repo.lockPatientAppointment(id, user.getId()));
        require(active(a), "Only an active provider appointment can be rescheduled");
        require(a.scheduledAt.isAfter(LocalDateTime.now(zone)), "Past appointments cannot be rescheduled");
        apply(user, a, r);
        repo.flush();
        notifications.send(user, "APPOINTMENT", "Rescheduled request is awaiting provider confirmation.");
        return a;
    }

    @Transactional
    public Appointment cancel(User user, Long id) {
        Appointment a = owned(repo.lockPatientAppointment(id, user.getId()));
        require(active(a) || "DEMO_BOOKED".equals(a.status), "Appointment is not active");
        a.status = "CANCELLED";
        a.slotKey = null;
        notifications.send(user, "APPOINTMENT", "Appointment cancelled in HealthAI.");
        return a;
    }

    // Role is provisioned by the database owner. Registration never grants provider access.
    private DoctorProfile provider(User user) {
        return doctors.findByAccount_IdAndActiveTrue(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "An active provider account is required"));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> providerMe(User user) {
        return doctors.findByAccount_IdAndActiveTrue(user.getId())
                .<Map<String, Object>>map(d -> Map.of("enabled", true, "doctor", view(d)))
                .orElseGet(() -> Map.of("enabled", false));
    }

    private static ProviderAppointment providerView(Appointment a) {
        // Do not expose the user's full profile, email, password, or medical records.
        return new ProviderAppointment(a.id, a.owner.getName(), a.scheduledAt, a.status,
                a.reason, Boolean.TRUE.equals(a.testProvider));
    }

    @Transactional(readOnly = true)
    public List<ProviderAppointment> providerAppointments(User user) {
        DoctorProfile d = provider(user);
        return repo.findByDoctorIdAndProviderBookingTrueOrderByScheduledAtDesc(d.id)
                .stream().map(AppointmentService::providerView).toList();
    }

    @Transactional
    public ProviderAppointment decide(User user, Long id, boolean confirm) {
        DoctorProfile d = provider(user);
        Appointment a = owned(repo.lockProviderAppointment(id, d.id));
        require("PENDING".equals(a.status), "Only pending requests can be reviewed");
        if (confirm) {
            require(a.scheduledAt.isAfter(LocalDateTime.now(zone)), "This appointment time has passed");
            a.status = "CONFIRMED";
        } else {
            a.status = "DECLINED";
            a.slotKey = null;
        }
        repo.flush();
        String detail = Boolean.TRUE.equals(a.testProvider)
                ? "Test provider " : "Your HealthAI provider ";
        notifications.send(a.owner, "APPOINTMENT", detail
                + (confirm ? "confirmed the appointment in HealthAI." : "declined the appointment request."));
        return providerView(a);
    }
}
