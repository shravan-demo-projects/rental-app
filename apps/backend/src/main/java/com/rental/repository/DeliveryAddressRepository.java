package com.rental.repository;

import com.rental.entity.DeliveryAddress;
import com.rental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {

    List<DeliveryAddress> findByUser(User user);

    List<DeliveryAddress> findBySessionId(String sessionId);
    
    void deleteBySessionId(String sessionId);
    
    @Query("""
    	    SELECT d FROM DeliveryAddress d
    	    WHERE d.street = :street
    	      AND d.city = :city
    	      AND d.state = :state
    	      AND d.zipCode = :zipCode
    	      AND d.latitude = :latitude
    	      AND d.longitude = :longitude
    	      AND ((:userId IS NOT NULL AND d.user.id = :userId) OR (:sessionId IS NOT NULL AND d.sessionId = :sessionId))
    	""")
    	Optional<DeliveryAddress> findDuplicateAddress(
    	    @Param("street") String street,
    	    @Param("city") String city,
    	    @Param("state") String state,
    	    @Param("zipCode") String zipCode,
    	    @Param("latitude") BigDecimal latitude,
    	    @Param("longitude") BigDecimal longitude,
    	    @Param("userId") Long userId,
    	    @Param("sessionId") String sessionId
    	);

}