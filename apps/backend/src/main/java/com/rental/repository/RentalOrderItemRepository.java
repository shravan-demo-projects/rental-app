//package com.rental.repository;
//
//import com.rental.entity.RentalOrderItem;
//import org.springframework.data.jpa.repository.JpaRepository;
//
//public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {
//}


 package com.rental.repository;

import com.rental.entity.RentalOrder;
import com.rental.entity.RentalOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for RentalOrderItem entity.
 */
@Repository
public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {

    /**
     * Finds all rental order items associated with a given rental order.
     * @param rentalOrder The RentalOrder entity.
     * @return A list of RentalOrderItem entities.
     */
    List<RentalOrderItem> findByRentalOrder(RentalOrder rentalOrder);
}