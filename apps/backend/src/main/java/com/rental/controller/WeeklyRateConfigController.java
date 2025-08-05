package com.rental.controller;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.WeeklyRateConfigDTO;
import com.rental.service.WeeklyRateConfigService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/weekly-rate-config")
@PreAuthorize("hasAuthority('ADMIN')")
public class WeeklyRateConfigController {

    private final WeeklyRateConfigService service;

    public WeeklyRateConfigController(WeeklyRateConfigService service) {
        this.service = service;
    }

    @PostMapping("/createweeklycharge")
    public ResponseEntity<SuccessResponse> create(@Valid @RequestBody WeeklyRateConfigDTO dto) {
        WeeklyRateConfigDTO created = service.create(dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Weekly rate config created successfully", created);
    }

    @PutMapping("/updateweeklycharge/{id}")
    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @Valid @RequestBody WeeklyRateConfigDTO dto) {
        WeeklyRateConfigDTO updated = service.update(id, dto);
        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate config updated successfully", updated);
    }

    @GetMapping("/getall")
    public ResponseEntity<SuccessResponse> get() {
        WeeklyRateConfigDTO cfg = service.get();
        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate config fetched successfully", cfg);
    }

    @DeleteMapping("/deleteweeklycharge/{id}")
    public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate config deleted successfully", id);
    }
}
