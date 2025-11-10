package com.rental.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Used by Admin to update referral settings dynamically
@Getter
@Setter
public class ReferralConfigDto {
    @NotNull(message = "Referral discount amount is required")
    @Min(value = 1, message = "Discount must be at least $1")
    private Double referralDiscount;

    @NotNull(message = "Coupon expiry days are required")
    @Min(value = 1, message = "Expiry days must be at least 1")
    private int couponExpiryDays;

    @NotNull(message = "isActive field is required")
    private boolean isActive;
}
