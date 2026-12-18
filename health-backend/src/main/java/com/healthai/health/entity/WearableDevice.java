package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="wearable_devices",indexes=@Index(columnList="user_id"))
public class WearableDevice extends OwnedEntity {
 public String name; public String provider; public String status;
}
