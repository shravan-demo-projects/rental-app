package com.rental.repository;

import com.rental.entity.DeliveryAddress;
import com.rental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {

    List<DeliveryAddress> findByUser(User user);

    List<DeliveryAddress> findBySessionId(String sessionId);
    
    void deleteBySessionId(String sessionId);
}