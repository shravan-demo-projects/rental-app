package com.rental.controller;

import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import com.rental.service.DriverService;
import jakarta.validation.Valid;

import java.util.List;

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

    @GetMapping("/search/by-name")
    public ResponseEntity<List<Driver>> getDriverByName(@RequestParam String name) {
        return driverService.getDriverByName(name);
    }

    @GetMapping("/search/available")
    public ResponseEntity<List<Driver>> getDriversByAvailableDateRange(
            @RequestParam String from,
            @RequestParam String to) {
        return driverService.getDriversByAvailableDateRange(from, to);
    }

    @GetMapping("/search/unavailable")
    public ResponseEntity<List<Driver>> getDriversUnavailableOn(
            @RequestParam String date) {
        return driverService.getDriversUnavailableOn(date);
    }

  
}
