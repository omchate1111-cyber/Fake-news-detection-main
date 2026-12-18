package com.healthai.health.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    public User account;

    @Column(name = "display_name", nullable = false, length = 120)
    public String displayName;

    @Column(nullable = false, length = 120)
    public String specialization;

    @Column(nullable = false, length = 150)
    public String hospital;

    @Column(nullable = false)
    public boolean active = true;

    @Column(name = "test_account", nullable = false)
    public boolean testAccount = true;
}
