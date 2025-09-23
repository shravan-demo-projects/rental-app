package com.rental.service;

import com.rental.dto.DriverDTO;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnavailabilityDTO;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;

public interface DriverService {

    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto);
    ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto);
    ResponseEntity<SuccessResponse> deleteDriver(Long id);

    ResponseEntity<?> getDriverById(Long id);        
    ResponseEntity<?> getAllDrivers();         

    ResponseEntity<SuccessResponse> getDriverByName(String name);
    ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to);
    ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date);

    ResponseEntity<SuccessResponse> getDrivers(
            int page,
            int size,
            String sortBy,
            String direction,
            String name,
            String city,
            String state,
            String licenseType,
            Boolean active,
            String availableOn,
            String unavailableOn,
            String joiningDate,
            String licenseExpiryDate,
            String vehicleId
    );

    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates();
    ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto);
    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id);
    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id);

    ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate);
    ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate);
}
