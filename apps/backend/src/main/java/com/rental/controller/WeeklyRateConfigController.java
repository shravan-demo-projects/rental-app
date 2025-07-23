//package com.rental.controller;

//
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.WeeklyRateDTO;
//import com.rental.service.WeeklyRateService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//
//@RestController
//@RequestMapping("/weekly-rates")
//@PreAuthorize("hasAuthority('ADMIN')")
//public class WeeklyRateController {
//
//    @Autowired
//    private WeeklyRateService weeklyRateService;
//
//    @PostMapping("/createweaklycharge")
//    public ResponseEntity<SuccessResponse> create(@RequestBody WeeklyRateDTO dto) {
//        WeeklyRateDTO created = weeklyRateService.createWeeklyRate(dto);
//        return ResponseBuilder.build(HttpStatus.CREATED, "Weekly rate created successfully", created);
//    }
//
//    @PutMapping("/updateweeklycharge/{id}")
//    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @RequestBody WeeklyRateDTO dto) {
//        WeeklyRateDTO updated = weeklyRateService.updateWeeklyRate(id, dto);
//        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate updated successfully", updated);
//    }
//
//    @DeleteMapping("/deleteweeklycharge/{id}")
//    public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
//        weeklyRateService.deleteWeeklyRate(id);
//        
//        String successDataMessage = "Weekly rate with ID " + id + " deleted successfully.";
//        
//        return ResponseBuilder.build(HttpStatus.OK, "Cost deleted successfully", successDataMessage);
//    }
//
//    @GetMapping("/getall")
//    public ResponseEntity<SuccessResponse> getAll() {
//        List<WeeklyRateDTO> list = weeklyRateService.getAllWeeklyRates();
//        return ResponseBuilder.build(HttpStatus.OK, "All weekly rates fetched successfully", list);
//    }
//
//    @GetMapping("/{id}")
//    public ResponseEntity<SuccessResponse> getById(@PathVariable Long id) {
//        WeeklyRateDTO dto = weeklyRateService.getWeeklyRateById(id);
//        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate fetched successfully", dto);
//    }
//}

// src/main/java/com/rental/controller/WeeklyRateConfigController.java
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
