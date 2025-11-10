package com.rental.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Getter
@Setter
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // coupon code visible to user
    @Column(unique = true, nullable = false)
    private String code;

//  owner of coupon
//    @ManyToOne
//    @JoinColumn(name = "user_email", nullable = false)
//    private User user;

    @Column(nullable = false)
    private String email;

    // discount amount in USD (change to percent if needed)
    private Double discountAmount;

    // true after used in a successful order
    private boolean isUsed = false;

    // admin can deactivate a coupon without deleting
    private boolean active = true;

    private LocalDate expiryDate;
    private LocalDateTime createdAt = LocalDateTime.now();
}