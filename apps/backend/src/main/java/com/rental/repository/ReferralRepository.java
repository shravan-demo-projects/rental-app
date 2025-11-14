package com.rental.repository;

import com.rental.entity.Referral;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReferralRepository extends JpaRepository<Referral, Long> {
    boolean existsByReferrerAndReferredEmail(String referrer, String referredEmail);

}
