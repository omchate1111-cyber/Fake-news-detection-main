package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="notifications",indexes=@Index(columnList="user_id"))
public class Notification extends OwnedEntity {
 public String type; public String message; public boolean readStatus=false;
}
