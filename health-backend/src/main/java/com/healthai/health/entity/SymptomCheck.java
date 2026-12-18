package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="symptom_checks",indexes=@Index(columnList="user_id"))
public class SymptomCheck extends OwnedEntity {
 @Column(length=2000) public String symptoms; public String duration; public String severity; @Column(length=4000) public String guidance; public String mode;
}
