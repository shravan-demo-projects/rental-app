package com.rental.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.rental.entity.Driver;
import com.rental.entity.DriverUnavailability;

@Repository
public interface DriverUnavailabilityRepository extends JpaRepository<DriverUnavailability, Long> {

	List<DriverUnavailability> findByDriver(Driver driver);

	@Query("SELECT u FROM DriverUnavailability u WHERE u.driver.id = :driverId AND u.unavailableFrom <= :date AND u.unavailableTo >= :date")
	List<DriverUnavailability> findByDriverIdAndDate(@Param("driverId") Long driverId, @Param("date") LocalDate date);

//	Optional<DriverUnavailability> findByDriverAndOrderId(Driver driver, Long id);

}
