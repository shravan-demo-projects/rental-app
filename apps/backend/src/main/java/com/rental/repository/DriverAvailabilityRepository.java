package com.rental.repository;

import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DriverAvailabilityRepository extends JpaRepository<DriverAvailability, Long> {

    boolean existsByDriverIdAndAvailableFromLessThanEqualAndAvailableToGreaterThanEqual(Long driverId, LocalDate from, LocalDate to);

	List<DriverAvailability> findByDriver(Driver driver);

	@Query("SELECT a FROM DriverAvailability a WHERE a.driver.id = :driverId AND a.availableFrom <= :date AND a.availableTo >= :date")
	List<DriverAvailability> findByDriverIdAndDate(@Param("driverId") Long driverId, @Param("date") LocalDate date);

}
