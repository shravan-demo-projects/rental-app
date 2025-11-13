package com.rental.serviceimpl;

import com.rental.dto.CouponDto;
import com.rental.dto.ReferralRequestDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.entity.Coupon;
import com.rental.entity.Referral;
import com.rental.entity.ReferralConfig;
import com.rental.entity.User;
import com.rental.globalexception.ReferralConfigNotFoundException;
import com.rental.repository.CouponRepository;
import com.rental.repository.ReferralConfigRepository;
import com.rental.repository.ReferralRepository;
import com.rental.repository.UserRepository;
import com.rental.service.EmailService;
import com.rental.service.ReferralService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class ReferralServiceImpl implements ReferralService {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ReferralRepository referralRepository;
    @Autowired
    private CouponRepository couponRepository;
    @Autowired
    private ReferralConfigRepository configRepository;
    @Autowired
    private EmailService emailService;

    @Value("${frontend.url.user}")
    private String userFrontendUrl;

    private static final Logger log = LoggerFactory.getLogger(ReferralServiceImpl.class);

    @Override
    @Transactional
    public String applyReferral(String referrerEmail, ReferralRequestDto referralRequestDto) {
        User referrer = userRepository.findByEmail(referrerEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Referrer not found."));

        // Check if referral program is active
        ReferralConfig config = configRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ReferralConfigNotFoundException("Referral config not found."));
        if (!config.isActive()) {
            return "Referral program is currently disabled";
        }

        // prevent self-referral   --->  commenting - verifying this at controller layer itself
//        if(referrerEmail.equals(referralRequestDto.getReferredEmail())) {
//            return "User cannot refer themselves.";
//        }

        // check if referral is already exist or not
//        if (referralRepository.existsByReferrerEmailAndReferredEmail(referrerEmail,
//                referralRequestDto.getReferredEmail())) {
//            throw new RuntimeException("Referral already exists for this user."+referralRequestDto.getReferredEmail());
//        }

        Referral referral = new Referral();
        referral.setReferrer(referrerEmail);
        referral.setReferred_email(referralRequestDto.getReferredEmail());

        referralRepository.save(referral);

        // Create coupons for both users
        createCoupon(referrerEmail, config);
        createCoupon(referralRequestDto.getReferredEmail(), config);

        // Send the referral invitation email
        
        String referrerName = (referrer.getFirstName() + " " + referrer.getLastName()).trim();
        String signupLink = userFrontendUrl.replace("/auth", "") + "/signup?referralCode=" + referrer.getEmail();
        emailService.sendReferralInvitation(referralRequestDto.getReferredEmail(), referrerName, signupLink);

        return "Coupons created successfully for both referrer and referred one.";
    }

    public void createCoupon(String userEmail, ReferralConfig config) {
        Coupon coupon = new Coupon();
        //coupon.setUser(user);
        coupon.setCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        coupon.setEmail(userEmail);
        coupon.setDiscountAmount(config.getReferralDiscountAmount());
        coupon.setExpiryDate(LocalDate.now().plusDays(config.getCouponExpiryDays()));

        couponRepository.save(coupon);
    }

    @Override
    public List<CouponDto> getAvailableCoupons(String userEmail) {
        LocalDate today = LocalDate.now();
        return couponRepository.findByEmailAndIsUsedFalseAndExpiryDateAfter(userEmail, today)
                .stream()
                .map(c -> new CouponDto(c.getCode(),c.getDiscountAmount(), c.getExpiryDate()))
                .collect(Collectors.toList());
    }

    @Override
    public void markCouponAsUsed(String couponCode, String email) {
        Coupon coupon = couponRepository.findByCodeAndEmail(couponCode, email)
                .orElseThrow(() -> new RuntimeException("Invalid or non-existent coupon"));
        coupon.setUsed(true);
        couponRepository.save(coupon);
        log.info("Coupon {} marked as used for user {}", couponCode, email);
    }

    @Override
    public BigDecimal getDiscountAmount(String couponCode, String email) {
        Coupon coupon = couponRepository.findByCodeAndEmail(couponCode, email)
                .orElseThrow(() -> new RuntimeException("Invalid or non-existent coupon"));

        if (coupon.isUsed()) {
            throw new RuntimeException("Coupon already used.");
        }

        if (coupon.getExpiryDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Coupon expired.");
        }

        return BigDecimal.valueOf(coupon.getDiscountAmount());
    }
}
