package com.rental.repository;

import com.rental.entity.RentalOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {
}
