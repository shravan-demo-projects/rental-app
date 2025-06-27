package com.rental.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.Driver;
import com.rental.entity.DriverUnavailability;

@Repository
public interface DriverUnavailabilityRepository extends JpaRepository<DriverUnavailability, Long> {

	List<DriverUnavailability> findByDriver(Driver driver);

}
