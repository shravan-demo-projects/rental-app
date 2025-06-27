package com.rental.repository;

import com.rental.entity.Driver;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long>, JpaSpecificationExecutor<Driver> {
	List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String name, String name2);

	List<Driver> findByIsActive(boolean b);

	Optional<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(String phoneNumber, String email, String licenseNumber, Long vehicleId);

	Optional<Driver> findByPhoneNumber(String phoneNumber);
	Optional<Driver> findByEmail(String email);
	Optional<Driver> findByLicenseNumber(String licenseNumber);
	Optional<Driver> findByVehicleId(Long vehicleId);

   
}
