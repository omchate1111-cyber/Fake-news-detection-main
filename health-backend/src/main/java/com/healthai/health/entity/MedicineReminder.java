package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="medicine_reminders",indexes=@Index(columnList="user_id"))
public class MedicineReminder extends OwnedEntity {
 @Column(nullable=false,length=120) public String name; public String dosage; public String instructions;
 public java.time.LocalDate startDate; public java.time.LocalDate endDate; public java.time.LocalTime scheduledTime; public boolean active=true;
}
