package com.rental.service;

import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import java.util.List;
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
}
