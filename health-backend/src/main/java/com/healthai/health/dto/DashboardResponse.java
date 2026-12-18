
package com.healthai.health.dto;

public class DashboardResponse {

    private String name;
    private String email;
    private String initials;

    private long appointments;
    private long medicalRecords;
    private long medicineReminders;

    public DashboardResponse(
            String name,
            String email,
            String initials,
            long appointments,
            long medicalRecords,
            long medicineReminders) {

        this.name = name;
        this.email = email;
        this.initials = initials;
        this.appointments = appointments;
        this.medicalRecords = medicalRecords;
        this.medicineReminders = medicineReminders;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getInitials() {
        return initials;
    }

    public long getAppointments() {
        return appointments;
    }

    public long getMedicalRecords() {
        return medicalRecords;
    }

    public long getMedicineReminders() {
        return medicineReminders;
    }
}
