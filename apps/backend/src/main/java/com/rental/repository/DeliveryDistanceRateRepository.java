package com.rental.repository;

import com.rental.entity.DeliveryDistanceRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryDistanceRateRepository extends JpaRepository<DeliveryDistanceRate, Long> {
    boolean existsByMaxMilesGreaterThanEqual(int maxMiles);
    Optional<DeliveryDistanceRate> findTopByOrderByMaxMilesDesc();
	boolean existsByMaxMiles(int maxMiles);
	Optional<DeliveryDistanceRate> findByMaxMiles(int maxMiles);
	List<DeliveryDistanceRate> findAllByOrderByMaxMilesAsc();
}
