//package com.rental.repository;
//
//import com.rental.entity.RentalOrder;
//import org.springframework.data.jpa.repository.JpaRepository;
//
//public interface RentalOrderRepository extends JpaRepository<RentalOrder, Long> {
//}


 package com.rental.repository;

import com.rental.entity.RentalOrder;
import com.rental.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for RentalOrder entity.
 */
@Repository
public interface RentalOrderRepository extends JpaRepository<RentalOrder, Long> {

    /**
     * Finds all rental orders associated with a given user.
     * @param user The user entity.
     * @return A list of RentalOrder entities.
     */
    List<RentalOrder> findByUser(User user);

    /**
     * Finds all rental orders associated with a given session ID (for guest orders).
     * @param sessionId The session ID string.
     * @return A list of RentalOrder entities.
     */
    List<RentalOrder> findBySessionId(String sessionId);

    /**
     * Custom method to find all rental orders with pagination and filtering capabilities.
     * This leverages Spring Data JPA's Specification for dynamic queries.
     * @param spec The Specification defining the query criteria.
     * @param pageable The Pageable object for pagination and sorting.
     * @return A Page of RentalOrder entities.
     */
    Page<RentalOrder> findAll(Specification<RentalOrder> spec, Pageable pageable);
}