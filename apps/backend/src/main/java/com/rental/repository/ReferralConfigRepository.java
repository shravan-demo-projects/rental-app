package com.rental.repository;

import com.rental.entity.ReferralConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReferralConfigRepository extends JpaRepository<ReferralConfig, Long> {
}
