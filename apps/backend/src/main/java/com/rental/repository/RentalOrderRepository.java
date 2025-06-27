package com.rental.repository;

import com.rental.entity.RentalOrder;
import com.rental.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RentalOrderRepository extends JpaRepository<RentalOrder, Long> {

    List<RentalOrder> findByUser(User user);

    List<RentalOrder> findBySessionId(String sessionId);

    Page<RentalOrder> findAll(Specification<RentalOrder> spec, Pageable pageable);
}