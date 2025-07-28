package com.rental.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.Driver;
import com.rental.entity.DriverTimeSlot;

@Repository
public interface DriverTimeSlotRepository extends JpaRepository<DriverTimeSlot, Long> {
 List<DriverTimeSlot> findByDriverAndDateBetweenAndAvailableTrue(
     Driver driver, LocalDate from, LocalDate to);

 Optional<DriverTimeSlot> findByDriverAndDateAndStartTimeAndEndTime(
     Driver driver, LocalDate date, LocalTime startTime, LocalTime endTime);

 void deleteByDriver(Driver driver);
}
