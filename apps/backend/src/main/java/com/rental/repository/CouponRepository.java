package com.rental.repository;

import com.rental.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    List<Coupon> findByEmailAndIsUsedFalseAndExpiryDateAfter(String userEmail, LocalDate expiryDate);

    Optional<Coupon> findByCodeAndEmail(String code, String email);
}
