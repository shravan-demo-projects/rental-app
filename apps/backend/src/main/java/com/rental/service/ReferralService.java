package com.rental.service;

import com.rental.dto.CouponDto;
import com.rental.dto.ReferralRequestDto;
import com.rental.dto.SuccessResponse;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

public interface ReferralService {
    String applyReferral(String userEmail, ReferralRequestDto dto);
    void completeReferral(String referredUserEmail, String referrerEmail);
    List<CouponDto> getAvailableCoupons(String userEmail);
    void markCouponAsUsed(String couponCode, String email);

    BigDecimal getDiscountAmount(String couponCode, String email);
}
