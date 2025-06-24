//package com.rental.repository;
//
//import com.rental.entity.DeliveryAddress;
//import com.rental.entity.User;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.stereotype.Repository;
//
//import java.util.List;
//import java.util.Optional;
//
//@Repository
//public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {
//    List<DeliveryAddress> findByUser(User user);
//    Optional<DeliveryAddress> findTopBySessionIdOrderByIdDesc(String sessionId);
//}


 package com.rental.repository;

import com.rental.entity.DeliveryAddress;
import com.rental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {

    /**
     * Finds all delivery addresses associated with a given user.
     * @param user The user entity.
     * @return A list of DeliveryAddress entities.
     */
    List<DeliveryAddress> findByUser(User user);

    /**
     * Finds a delivery address associated with a given session ID.
     * For guest users, there might be only one address per session, or multiple if allowed.
     * This method assumes one for simplicity or retrieves all matching the sessionId.
     * @param sessionId The session ID string.
     * @return A list of DeliveryAddress entities.
     */
    List<DeliveryAddress> findBySessionId(String sessionId);

    /**
     * Deletes delivery addresses associated with a given session ID.
     * This is useful after a guest cart is merged or an order is placed.
     * @param sessionId The session ID string.
     */
    void deleteBySessionId(String sessionId);
}