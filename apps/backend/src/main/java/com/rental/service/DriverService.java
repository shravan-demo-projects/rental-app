package com.rental.service;

import com.rental.dto.AvailabilityDateRangeDTO;
import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;

public interface DriverService {

	    ResponseEntity<String> addDriver(DriverDTO dto);	
	    ResponseEntity<String> updateDriver(Long id, DriverDTO dto);
	    ResponseEntity<String> deleteDriver(Long id);
	    ResponseEntity<Driver> getDriverById(Long id);
	    ResponseEntity<List<Driver>> getAllDrivers();
	    ResponseEntity<List<Driver>> getDriverByName(String name);
	    ResponseEntity<List<Driver>> getDriversByAvailableDateRange(String from, String to);
	    ResponseEntity<List<Driver>> getDriversUnavailableOn(String date);
	    
	    ResponseEntity<Map<String, Object>> getDrivers(
	    	    int page, int size, String sortBy, String direction,
	    	    String name, String city, String state, String licenseType,
	    	    Boolean active, String availableOn, String unavailableOn,
	    	    String joiningDate, String licenseExpiryDate, Long vehicleId
	    	);

	    
	    ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates();


}
