package com.rental.repository;

import com.rental.entity.DriverAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface DriverAvailabilityRepository extends JpaRepository<DriverAvailability, Long> {

    boolean existsByDriverIdAndAvailableFromLessThanEqualAndAvailableToGreaterThanEqual(Long driverId, LocalDate from, LocalDate to);
}
