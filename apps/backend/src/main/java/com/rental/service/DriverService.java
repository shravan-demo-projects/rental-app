package com.rental.service;

import com.rental.dto.*;
import org.springframework.http.ResponseEntity;

public interface DriverService {

   
    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto);
    ResponseEntity<SuccessResponse> updateDriver(Long driverId, DriverDTO dto);
    ResponseEntity<SuccessResponse> deleteDriver(Long driverId);

    ResponseEntity<SuccessResponse> getDriverById(Long driverId);
    ResponseEntity<SuccessResponse> getAllDrivers();
    ResponseEntity<SuccessResponse> getDriverByName(String name);

    ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to);
    ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date);

    ResponseEntity<SuccessResponse> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId);

    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates();
    ResponseEntity<SuccessResponse> addUnavailability(Long driverId, UnavailabilityDTO dto);
    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long driverId);
    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long driverId);
}

