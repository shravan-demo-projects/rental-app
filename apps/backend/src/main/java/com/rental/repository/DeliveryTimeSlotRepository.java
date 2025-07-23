package com.rental.repository;

import com.rental.entity.DeliveryTimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryTimeSlotRepository extends JpaRepository<DeliveryTimeSlot, Long> {
    Optional<DeliveryTimeSlot> findByStartTimeAndEndTime(LocalTime startTime, LocalTime endTime);

    List<DeliveryTimeSlot> findAllByOrderByStartTimeAsc();
}