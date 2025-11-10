package com.rental.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "referral_config")
@Getter
@Setter
public class ReferralConfig {
    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id=1L;

    // amount given to both parties by default
    private Double referralDiscountAmount = 10.0;

    // coupon validity in days
    private int couponExpiryDays = 30;

    // toggle program
    private boolean isActive = true;
}
