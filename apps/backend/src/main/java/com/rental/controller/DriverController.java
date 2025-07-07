//package com.rental.controller;
//
//import com.rental.dto.DriverDTO;
//import com.rental.dto.UnavailabilityDTO;
//import com.rental.entity.Driver;
//import com.rental.service.DriverService;
//import jakarta.validation.Valid;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//@RestController
//@RequestMapping("/drivers")
//public class DriverController {
//
//	@Autowired
//    DriverService driverService;
//
//    @PostMapping("/driver")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> addDriver(@Valid @RequestBody DriverDTO dto) {
//       return driverService.addDriver(dto);
//    }
//    
//
//    @PutMapping("/driver/{driverId}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> updateDriver(@PathVariable Long driverId, @Valid @RequestBody DriverDTO dto) {
//        return driverService.updateDriver(driverId, dto);
//    }
//
//    @DeleteMapping("/driver/{driverId}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> deleteDriver(@PathVariable Long driverId) {
//        return driverService.deleteDriver(driverId);
//    }
//
//    @GetMapping("/driver/{driverId}")
//    public ResponseEntity<Driver> getDriverById(@PathVariable Long driverId) {
//        return driverService.getDriverById(driverId);
//    }
//
//    @GetMapping("/all")
//    public ResponseEntity<List<Driver>> getAllDrivers() {
//        return driverService.getAllDrivers();
//    }
//
//    @GetMapping("/by-name")
//    public ResponseEntity<List<Driver>> getDriverByName(@RequestParam String name) {
//        return driverService.getDriverByName(name);
//    }
//
//    @GetMapping("/availabledrivers")
//    public ResponseEntity<List<Driver>> getDriversByAvailableDateRange(
//            @RequestParam String from,
//            @RequestParam String to) {
//        return driverService.getDriversByAvailableDateRange(from, to);
//    }
//
//    @GetMapping("/unavailabledrivers")
//    public ResponseEntity<List<Driver>> getDriversUnavailableOn(
//            @RequestParam String date) {
//        return driverService.getDriversUnavailableOn(date);
//    }
//    
//    
//    @GetMapping("/alldrivers")
//    public ResponseEntity<Map<String, Object>> searchDrivers(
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
//        return driverService.getDrivers(
//                page, size, sortBy, direction,
//                name, city, state, licenseType,
//                active, availableOn, unavailableOn, joiningDate, licenseExpiryDate, vehicleId
//        );
//    }
//    
//    @GetMapping("/available-dates")
//    public ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates() {
//        return driverService.getAllUniqueAvailableDates();
//    }
//    
//    @PostMapping("/{driverId}/add-unavailability")
//    public ResponseEntity<String> addDriverUnavailability(
//            @PathVariable Long driverId,
//            @RequestBody UnavailabilityDTO dto
//    ) {
//        return driverService.addUnavailability(driverId, dto);
//    }
//    
//    
//    @GetMapping("/{driverId}/available-dates")
//    public ResponseEntity<List<LocalDate>> getAvailableDatesForDriver(@PathVariable Long driverId) {
//        return driverService.getAvailableDatesForDriver(driverId);
//    }
//
//    
//    @GetMapping("/{driverId}/actualavailable-dates")
//    public ResponseEntity<List<LocalDate>> getActualAvailableDates(@PathVariable Long driverId) {
//        return driverService.getActualAvailableDatesForDriver(driverId);
//    }
//
//}

package com.rental.controller;

import com.rental.dto.*;
import com.rental.service.DriverService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/drivers")
public class DriverController {

    @Autowired
    private DriverService driverService;

    /* ─────────── CRUD ─────────── */

    @PostMapping("/driver")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> addDriver(@Valid @RequestBody DriverDTO dto,
                                                     HttpServletRequest request) {
        return driverService.addDriver(dto, request);
    }

    @PutMapping("/driver/{driverId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updateDriver(@PathVariable Long driverId,
                                                        @Valid @RequestBody DriverDTO dto,
                                                        HttpServletRequest request) {
        return driverService.updateDriver(driverId, dto, request);
    }

    @DeleteMapping("/driver/{driverId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteDriver(@PathVariable Long driverId,
                                                        HttpServletRequest request) {
        return driverService.deleteDriver(driverId, request);
    }

    /* ─────────── SIMPLE GETs ─────────── */

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<SuccessResponse> getDriverById(@PathVariable Long driverId,
                                                         HttpServletRequest request) {
        return driverService.getDriverById(driverId, request);
    }

    @GetMapping("/all")
    public ResponseEntity<SuccessResponse> getAllDrivers(HttpServletRequest request) {
        return driverService.getAllDrivers(request);
    }

    @GetMapping("/by-name")
    public ResponseEntity<SuccessResponse> getDriverByName(@RequestParam String name,
                                                           HttpServletRequest request) {
        return driverService.getDriverByName(name, request);
    }

    /* ─────────── Availability Queries ─────────── */

    @GetMapping("/availabledrivers")
    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(@RequestParam String from,
                                                                          @RequestParam String to,
                                                                          HttpServletRequest request) {
        return driverService.getDriversByAvailableDateRange(from, to, request);
    }

    @GetMapping("/unavailabledrivers")
    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(@RequestParam String date,
                                                                   HttpServletRequest request) {
        return driverService.getDriversUnavailableOn(date, request);
    }

    /* ─────────── Search with Paging ─────────── */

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
            @RequestParam(required = false) Long vehicleId,
            HttpServletRequest request
    ) {
        return driverService.getDrivers(page, size, sortBy, direction, name, city, state,
                                        licenseType, active, availableOn, unavailableOn,
                                        joiningDate, licenseExpiryDate, vehicleId, request);
    }

    /* ─────────── Calendars ─────────── */

    @GetMapping("/available-dates")
    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates(HttpServletRequest request) {
        return driverService.getAllUniqueAvailableDates(request);
    }

    @PostMapping("/{driverId}/add-unavailability")
    public ResponseEntity<SuccessResponse> addDriverUnavailability(@PathVariable Long driverId,
                                                                   @RequestBody UnavailabilityDTO dto,
                                                                   HttpServletRequest request) {
        return driverService.addUnavailability(driverId, dto, request);
    }

    @GetMapping("/{driverId}/available-dates")
    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(@PathVariable Long driverId,
                                                                      HttpServletRequest request) {
        return driverService.getAvailableDatesForDriver(driverId, request);
    }

    @GetMapping("/{driverId}/actualavailable-dates")
    public ResponseEntity<SuccessResponse> getActualAvailableDates(@PathVariable Long driverId,
                                                                   HttpServletRequest request) {
        return driverService.getActualAvailableDatesForDriver(driverId, request);
    }
}
