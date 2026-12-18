package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="medicine_logs",indexes=@Index(columnList="user_id"), uniqueConstraints=@UniqueConstraint(columnNames={"reminder_id","dose_date"}))
public class MedicineLog extends OwnedEntity {
 @Column(name="reminder_id",nullable=false) public Long reminderId; @Column(name="dose_date",nullable=false) public java.time.LocalDate doseDate; public String status;
}
