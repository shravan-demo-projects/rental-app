package com.rental.repository;

import com.rental.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    boolean existsByDriverIdAndDeliveryDate(Long driverId, LocalDate deliveryDate);
}
