package com.rental.repository;

import com.rental.entity.WeeklyRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WeeklyRateRepository extends JpaRepository<WeeklyRate, Long> {
    boolean existsByWeek(int week);
    Optional<WeeklyRate> findByWeek(int week);
}
