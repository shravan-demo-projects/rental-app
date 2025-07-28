package com.rental.repository;

import com.rental.entity.RentalOrder;
import com.rental.entity.RentalOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {

    List<RentalOrderItem> findByRentalOrder(RentalOrder rentalOrder);

	List<RentalOrderItem> findByRentalOrderIsNull();
}