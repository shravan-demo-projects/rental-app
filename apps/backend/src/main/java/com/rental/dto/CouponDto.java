package com.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
public class CouponDto {
    private String code;
    private Double discountAmount;
    private LocalDate expiryDate;
}

