//package com.rental.controller;
//
//import com.rental.dto.WeeklyRateDTO;
//import com.rental.service.WeeklyRateService;
//import org.springframework.beans.factory.annotation.Autowired;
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
//	@Autowired
//    private WeeklyRateService weeklyRateService;
//
//    @PostMapping("/createweaklycharge")
//    public ResponseEntity<WeeklyRateDTO> create(@RequestBody WeeklyRateDTO dto) {
//        return ResponseEntity.ok(weeklyRateService.createWeeklyRate(dto));
//    }
//
//    @PutMapping("/updateweeklycharge/{id}")
//    public ResponseEntity<WeeklyRateDTO> update(@PathVariable Long id, @RequestBody WeeklyRateDTO dto) {
//        return ResponseEntity.ok(weeklyRateService.updateWeeklyRate(id, dto));
//    }
//
//    @DeleteMapping("/deleteweeklycharge/{id}")
//    public ResponseEntity<Void> delete(@PathVariable Long id) {
//        weeklyRateService.deleteWeeklyRate(id);
//        return ResponseEntity.noContent().build();
//    }
//
//    @GetMapping("/getall")
//    public ResponseEntity<List<WeeklyRateDTO>> getAll() {
//        return ResponseEntity.ok(weeklyRateService.getAllWeeklyRates());
//    }
//
//    @GetMapping("/{id}")
//    public ResponseEntity<WeeklyRateDTO> getById(@PathVariable Long id) {
//        return ResponseEntity.ok(weeklyRateService.getWeeklyRateById(id));
//    }
//}

package com.rental.controller;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.WeeklyRateDTO;
import com.rental.service.WeeklyRateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/weekly-rates")
@PreAuthorize("hasAuthority('ADMIN')")
public class WeeklyRateController {

    @Autowired
    private WeeklyRateService weeklyRateService;

    @PostMapping("/createweaklycharge")
    public ResponseEntity<SuccessResponse> create(@RequestBody WeeklyRateDTO dto) {
        WeeklyRateDTO created = weeklyRateService.createWeeklyRate(dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Weekly rate created successfully", created);
    }

    @PutMapping("/updateweeklycharge/{id}")
    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @RequestBody WeeklyRateDTO dto) {
        WeeklyRateDTO updated = weeklyRateService.updateWeeklyRate(id, dto);
        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate updated successfully", updated);
    }

    @DeleteMapping("/deleteweeklycharge/{id}")
    public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
        weeklyRateService.deleteWeeklyRate(id);
        
        String successDataMessage = "Weekly rate with ID " + id + " deleted successfully.";
        
        return ResponseBuilder.build(HttpStatus.OK, "Cost deleted successfully", successDataMessage);
    }

    @GetMapping("/getall")
    public ResponseEntity<SuccessResponse> getAll() {
        List<WeeklyRateDTO> list = weeklyRateService.getAllWeeklyRates();
        return ResponseBuilder.build(HttpStatus.OK, "All weekly rates fetched successfully", list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getById(@PathVariable Long id) {
        WeeklyRateDTO dto = weeklyRateService.getWeeklyRateById(id);
        return ResponseBuilder.build(HttpStatus.OK, "Weekly rate fetched successfully", dto);
    }
}

