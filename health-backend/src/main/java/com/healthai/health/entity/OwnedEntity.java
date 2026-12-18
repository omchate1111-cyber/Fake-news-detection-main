package com.healthai.health.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
@MappedSuperclass
public abstract class OwnedEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @JsonIgnore @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false,updatable=false) public User owner;
 @Column(nullable=false,updatable=false) public Instant createdAt=Instant.now();
}
