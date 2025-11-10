package com.rental.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "referrals")
@Getter
@Setter
public class Referral {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The User who referred
    @Column(name = "referrer_email", nullable = false)
    private String referrer;

    // The User who was referred
    @Column(nullable = false)
    private String referred_email;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
