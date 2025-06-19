package com.rental.controller;

import com.rental.dto.DriverDTO;
import com.rental.service.DriverService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/drivers")
public class DriverController {

	@Autowired
    DriverService driverService;

    @PostMapping("/driver")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<DriverDTO> addDriver(@RequestBody @Valid DriverDTO dto) {
        return ResponseEntity.ok(driverService.createDriver(dto));
    }

    @GetMapping("/available-dates")
    public ResponseEntity<List<LocalDate>> getAvailableDates() {
        return ResponseEntity.ok(driverService.getMergedAvailableDates());
    }

    @GetMapping("/driver-status")
    public ResponseEntity<Map<Long, String>> getDriverStatus(@RequestParam LocalDate date) {
        return ResponseEntity.ok(driverService.getDriverStatuses(date));
    }
}
