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
public class DashboardService {
 private final UserRepository users;private final AppointmentRepository appointments;private final MedicalRecordRepository records;private final MedicineReminderRepository medicine;private final NotificationRepository notifications;private final ZoneId zone;
 public DashboardService(UserRepository users,AppointmentRepository appointments,MedicalRecordRepository records,MedicineReminderRepository medicine,NotificationRepository notifications,@org.springframework.beans.factory.annotation.Value("${health.zone}") String zone){this.users=users;this.appointments=appointments;this.records=records;this.medicine=medicine;this.notifications=notifications;this.zone=ZoneId.of(zone);}
 public Map<String,Object> getDashboard(User principal){
  var u=owned(users.findById(principal.getId()));var id=u.getId();String[] parts=u.getName().strip().split("\s+");String initials=parts[0].isEmpty()?"?":parts[0].substring(0,1)+(parts.length>1?parts[parts.length-1].substring(0,1):"");
  var now=LocalDateTime.now(zone);var today=now.toLocalDate();var out=new LinkedHashMap<String,Object>();
  out.put("name",u.getName());out.put("email",u.getEmail());out.put("initials",initials.toUpperCase(Locale.ROOT));out.put("profile",UserService.view(u));
  out.put("appointments",appointments.countByOwnerId(id));out.put("medicalRecords",records.countByOwnerId(id));
  out.put("medicineReminders",medicine.findByOwnerIdOrderByCreatedAtDesc(id).stream().filter(m->m.active&&!today.isBefore(m.startDate)&&!today.isAfter(m.endDate)).count());
  out.put("upcomingAppointments",appointments.findByOwnerIdOrderByCreatedAtDesc(id).stream().filter(a->("PENDING".equals(a.status)||"CONFIRMED".equals(a.status)||"DEMO_BOOKED".equals(a.status))&&a.scheduledAt!=null&&a.scheduledAt.isAfter(now)).sorted(Comparator.comparing(a->a.scheduledAt)).limit(5).toList());
  out.put("recentMedicalRecords",records.metadata(id).stream().limit(5).toList());out.put("notifications",notifications.findByOwnerIdOrderByCreatedAtDesc(id).stream().limit(10).toList());return out;
 }
}
