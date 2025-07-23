//package com.rental.controller;


//
//import com.rental.dto.*;
//
//import com.rental.service.DriverService;
//import jakarta.validation.Valid;
//
//import java.time.LocalDate;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/drivers")
//public class DriverController {
//	
//
//    @Autowired
//    private DriverService driverService;
//    
//    
//    @PostMapping("/driver")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<SuccessResponse> addDriver(@Valid @RequestBody DriverDTO dto) {
//        return driverService.addDriver(dto);
//    }
//
//    @PutMapping("/driver/{driverId}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<SuccessResponse> updateDriver(@PathVariable Long driverId,
//                                                        @Valid @RequestBody DriverDTO dto) {
//        return driverService.updateDriver(driverId, dto);
//    }
//
//    @DeleteMapping("/driver/{driverId}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<SuccessResponse> deleteDriver(@PathVariable Long driverId) {
//        return driverService.deleteDriver(driverId);
//    }
//
//    @GetMapping("/driver/{driverId}")
//    public ResponseEntity<?> getDriverById(@PathVariable Long driverId) {
//        return driverService.getDriverById(driverId);
//    }
//
//    @GetMapping("/all")
//    public ResponseEntity<?> getAllDrivers() {
//        return driverService.getAllDrivers();
//    }
//    
//    @GetMapping("/by-name")
//    public ResponseEntity<SuccessResponse> getDriverByName(@RequestParam String name) {
//        return driverService.getDriverByName(name);
//    }
//
//
//    @GetMapping("/availabledrivers")
//    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(@RequestParam String from,
//                                                                          @RequestParam String to) {
//        return driverService.getDriversByAvailableDateRange(from, to);
//    }
//
//    @GetMapping("/unavailabledrivers")
//    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(@RequestParam String date) {
//        return driverService.getDriversUnavailableOn(date);
//    }
//    
//    @GetMapping("/alldrivers")
//    public ResponseEntity<SuccessResponse> searchDrivers(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String name,
//            @RequestParam(required = false) String city,
//            @RequestParam(required = false) String state,
//            @RequestParam(required = false) String licenseType,
//            @RequestParam(required = false) Boolean active,
//            @RequestParam(required = false) String availableOn,
//            @RequestParam(required = false) String unavailableOn,
//            @RequestParam(required = false) String joiningDate,
//            @RequestParam(required = false) String licenseExpiryDate,
//            @RequestParam(required = false) Long vehicleId
//    ) {
//        return driverService.getDrivers(page, size, sortBy, direction, name, city, state,
//                                        licenseType, active, availableOn, unavailableOn,
//                                        joiningDate, licenseExpiryDate, vehicleId);
//    }
//
//    @GetMapping("/available-dates")
//    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
//        return driverService.getAllUniqueAvailableDates();
//    }
//
//    @PostMapping("/{driverId}/add-unavailability")
//    public ResponseEntity<SuccessResponse> addDriverUnavailability(@PathVariable Long driverId,
//                                                                   @RequestBody UnavailabilityDTO dto) {
//        return driverService.addUnavailability(driverId, dto);
//    }
//
//    @GetMapping("/{driverId}/available-dates")
//    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(@PathVariable Long driverId) {
//        return driverService.getAvailableDatesForDriver(driverId);
//    }
//
//    @GetMapping("/{driverId}/actualavailable-dates")
//    public ResponseEntity<SuccessResponse> getActualAvailableDates(@PathVariable Long driverId) {
//        return driverService.getActualAvailableDatesForDriver(driverId);
//        
//    }
//    
//    @GetMapping("/delivery-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return driverService.getAvailableDeliverySlotsForHomeDelivery(startDate, endDate);
//    }
//    
//}

//==============================

package com.rental.controller;
import com.rental.dto.DriverDTO;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnavailabilityDTO;
import com.rental.service.DriverService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/drivers")
public class DriverController {

    @Autowired
    private DriverService driverService;
    
    @PostMapping("/driver")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> addDriver(@Valid @RequestBody DriverDTO dto) {
        return driverService.addDriver(dto);
    }

    @PutMapping("/driver/{driverId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updateDriver(@PathVariable Long driverId,
                                                        @Valid @RequestBody DriverDTO dto) {
        return driverService.updateDriver(driverId, dto);
    }

    @DeleteMapping("/driver/{driverId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteDriver(@PathVariable Long driverId) {
        return driverService.deleteDriver(driverId);
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<?> getDriverById(@PathVariable Long driverId) {
        return driverService.getDriverById(driverId);
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllDrivers() {
        return driverService.getAllDrivers();
    }
    @GetMapping("/by-name")
    public ResponseEntity<SuccessResponse> getDriverByName(@RequestParam String name) {
        return driverService.getDriverByName(name);
    }

    @GetMapping("/availabledrivers") 
    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(@RequestParam String from,
                                                                          @RequestParam String to) {
        return driverService.getDriversByAvailableDateRange(from, to);
    }

    @GetMapping("/unavailabledrivers")
    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(@RequestParam String date) {
        return driverService.getDriversUnavailableOn(date);
    }

    @GetMapping("/alldrivers")
    public ResponseEntity<SuccessResponse> searchDrivers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String licenseType,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String availableOn,
            @RequestParam(required = false) String unavailableOn,
            @RequestParam(required = false) String joiningDate,
            @RequestParam(required = false) String licenseExpiryDate,
            @RequestParam(required = false) Long vehicleId
    ) {
        return driverService.getDrivers(page, size, sortBy, direction, name, city, state,
                                        licenseType, active, availableOn, unavailableOn,
                                        joiningDate, licenseExpiryDate, vehicleId);
    }
    @GetMapping("/available-dates") 
    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
        return driverService.getAllUniqueAvailableDates();
    }

    @PostMapping("/{driverId}/add-unavailability")
    public ResponseEntity<SuccessResponse> addDriverUnavailability(@PathVariable Long driverId,
                                                                   @Valid @RequestBody UnavailabilityDTO dto) { 
        return driverService.addUnavailability(driverId, dto);
    }

    @GetMapping("/{driverId}/available-dates")
    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(@PathVariable Long driverId) {
        return driverService.getAvailableDatesForDriver(driverId);
    }

    @GetMapping("/{driverId}/actualavailable-dates")
    public ResponseEntity<SuccessResponse> getActualAvailableDates(@PathVariable Long driverId) {
        return driverService.getActualAvailableDatesForDriver(driverId);
    }

    @GetMapping("/delivery-slots/labels")
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return driverService.getAvailableDeliverySlotLabelsForHomeDelivery(startDate, endDate);
    }
    
    @GetMapping("/delivery-slots/unique-flat-labels")
    public ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return driverService.getUniqueAvailableDeliverySlotLabels(startDate, endDate);
    }
}