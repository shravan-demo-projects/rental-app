//package com.rental.service;

//
//import com.rental.dto.*;
//
//import java.time.LocalDate;
//
//import org.springframework.http.ResponseEntity;
//
//public interface DriverService {
//
//   
//    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto);
//    ResponseEntity<SuccessResponse> updateDriver(Long driverId, DriverDTO dto);
//    ResponseEntity<SuccessResponse> deleteDriver(Long driverId);
//
//    ResponseEntity<?> getDriverById(Long driverId);
//    ResponseEntity<?> getAllDrivers();
//    ResponseEntity<SuccessResponse> getDriverByName(String name);
//
//    ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to);
//    ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date);
//
//    ResponseEntity<SuccessResponse> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId);
//
//    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates();
//    ResponseEntity<SuccessResponse> addUnavailability(Long driverId, UnavailabilityDTO dto);
//    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long driverId);
//    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long driverId);
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//
//}

//=========================
//
//package com.rental.service;
//
//import com.rental.dto.DriverDTO;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.UnavailabilityDTO;
//import org.springframework.http.ResponseEntity;
//
//import java.time.LocalDate;
//
//public interface DriverService {
//
//    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto);
//
//    ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto);
//
//    ResponseEntity<SuccessResponse> deleteDriver(Long id);
//
//    ResponseEntity<?> getDriverById(Long id);
//
//    ResponseEntity<?> getAllDrivers();
//
//    ResponseEntity<SuccessResponse> getDriverByName(String name);
//
//    ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to);
//
//    ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date);
//
//    ResponseEntity<SuccessResponse> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId
//    );
//
//    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates();
//
//    ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto);
//
//    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id);
//
//    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id);
//    
//    
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//   
//    ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate);
//
//}

package com.rental.service;

import com.rental.dto.DriverDTO;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnavailabilityDTO;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;

public interface DriverService {

    /* ===== CRUD ===== */
    ResponseEntity<SuccessResponse> addDriver(DriverDTO dto);
    ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto);
    ResponseEntity<SuccessResponse> deleteDriver(Long id);

    /* ===== Fetch single / list ===== */
    ResponseEntity<?> getDriverById(Long id);          // keeps “?” to mirror existing impl
    ResponseEntity<?> getAllDrivers();                  // shallow list

    /* ===== Searches ===== */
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

    /* ===== Availability / Unavailability ===== */
    ResponseEntity<SuccessResponse> getAllUniqueAvailableDates();
    ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto);
    ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id);
    ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id);

    /* ===== Delivery slot label helpers ===== */
    ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate);
    ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate);
}
