//package com.rental.service;
//
//import com.rental.dto.DriverDTO;
//import com.rental.dto.UnavailabilityDTO;
//import com.rental.entity.Driver;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//import org.springframework.http.ResponseEntity;
//
//public interface DriverService {
//
//	    ResponseEntity<String> addDriver(DriverDTO dto);	
//	    ResponseEntity<String> updateDriver(Long driverId, DriverDTO dto);
//	    ResponseEntity<String> deleteDriver(Long driverId);
//	    ResponseEntity<Driver> getDriverById(Long driverId);
//	    ResponseEntity<List<Driver>> getAllDrivers();
//	    ResponseEntity<List<Driver>> getDriverByName(String name);
//	    ResponseEntity<List<Driver>> getDriversByAvailableDateRange(String from, String to);
//	    ResponseEntity<List<Driver>> getDriversUnavailableOn(String date);
//	    
//	    ResponseEntity<Map<String, Object>> getDrivers(
//	    	    int page, int size, String sortBy, String direction,
//	    	    String name, String city, String state, String licenseType,
//	    	    Boolean active, String availableOn, String unavailableOn,
//	    	    String joiningDate, String licenseExpiryDate, Long vehicleId
//	    	);
//
//	    
//	    ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates();
//	    
//
//	    ResponseEntity<String> addUnavailability(Long driverId, UnavailabilityDTO dto);
//	    
//	    ResponseEntity<List<LocalDate>> getAvailableDatesForDriver(Long driverId);
//	    
//	    public ResponseEntity<List<LocalDate>> getActualAvailableDatesForDriver(Long driverId);
//	}
//
//
//

package com.rental.service;

import com.rental.dto.*;
import java.time.LocalDate;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

public interface DriverService {

    /* CRUD */
    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto, HttpServletRequest request);
    ResponseEntity<SuccessResponse> updateDriver(Long driverId, DriverDTO dto, HttpServletRequest request);
    ResponseEntity<SuccessResponse> deleteDriver(Long driverId, HttpServletRequest request);

    /* Simple GETs */
    ResponseEntity<SuccessResponse> getDriverById(Long driverId, HttpServletRequest request);
    ResponseEntity<SuccessResponse> getAllDrivers(HttpServletRequest request);
    ResponseEntity<SuccessResponse> getDriverByName(String name, HttpServletRequest request);

    /* Availability */
    ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to, HttpServletRequest request);
    ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date, HttpServletRequest request);

    /* Search & paging */
    ResponseEntity<SuccessResponse> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId,
            HttpServletRequest request);

    /* Calendar helpers */
    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates(HttpServletRequest request);
    ResponseEntity<SuccessResponse> addUnavailability(Long driverId, UnavailabilityDTO dto, HttpServletRequest request);
    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long driverId, HttpServletRequest request);
    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long driverId, HttpServletRequest request);
}

