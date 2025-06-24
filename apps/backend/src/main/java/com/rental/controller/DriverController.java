package com.rental.controller;

import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import com.rental.service.DriverService;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/drivers")
public class DriverController {

	@Autowired
    DriverService driverService;

    @PostMapping("/driver")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> addDriver(@Valid @RequestBody DriverDTO dto) {
       return driverService.addDriver(dto);
    }
    

    @PutMapping("/driver/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateDriver(@PathVariable Long id, @Valid @RequestBody DriverDTO dto) {
        return driverService.updateDriver(id, dto);
    }

    @DeleteMapping("/driver/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteDriver(@PathVariable Long id) {
        return driverService.deleteDriver(id);
    }

    @GetMapping("/driver/{id}")
    public ResponseEntity<Driver> getDriverById(@PathVariable Long id) {
        return driverService.getDriverById(id);
    }

    @GetMapping("/all")
    public ResponseEntity<List<Driver>> getAllDrivers() {
        return driverService.getAllDrivers();
    }

    @GetMapping("/by-name")
    public ResponseEntity<List<Driver>> getDriverByName(@RequestParam String name) {
        return driverService.getDriverByName(name);
    }

    @GetMapping("/availabledrivers")
    public ResponseEntity<List<Driver>> getDriversByAvailableDateRange(
            @RequestParam String from,
            @RequestParam String to) {
        return driverService.getDriversByAvailableDateRange(from, to);
    }

    @GetMapping("/unavailabledrivers")
    public ResponseEntity<List<Driver>> getDriversUnavailableOn(
            @RequestParam String date) {
        return driverService.getDriversUnavailableOn(date);
    }
    
    
    @GetMapping("/alldrivers")
    public ResponseEntity<Map<String, Object>> searchDrivers(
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
        return driverService.getDrivers(
                page, size, sortBy, direction,
                name, city, state, licenseType,
                active, availableOn, unavailableOn, joiningDate, licenseExpiryDate, vehicleId
        );
    }
    
    @GetMapping("/available-dates")
    public ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates() {
        return driverService.getAllUniqueAvailableDates();
    }
}
