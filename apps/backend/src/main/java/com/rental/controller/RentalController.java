//package com.rental.controller;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import jakarta.validation.Valid; // Ensure this import is correct for your Spring Boot version
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired
//    private RentalService rentalService;
//
//    @PostMapping("/initiate")
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
//        return rentalService.initiateRentalOrder(request);
//    }
//
//    @GetMapping("/{orderId}")
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(@PathVariable Long orderId) {
//        return rentalService.getRentalOrderById(orderId);
//    }
//
//    @GetMapping("/user/{userId}")
//    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(@PathVariable Long userId) {
//        return rentalService.getRentalOrdersByUser(userId);
//    }
//
//    @GetMapping
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) Long driverId,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
//    }
//   
//    @PostMapping("/{orderId}/assign-driver/{driverId}")
//    public ResponseEntity<String> assignDriverToOrder(@PathVariable Long orderId, @PathVariable Long driverId) {
//        return rentalService.assignDriverToOrder(orderId, driverId);
//    }
//
//    @PutMapping("/{orderId}/return")
//    public ResponseEntity<String> returnRentalOrder(@PathVariable Long orderId) {
//        return rentalService.returnRentalOrder(orderId);
//    }
//    
//    @PutMapping("/{orderId}/details")
//    public ResponseEntity<String> updateRentalDetails(
//            @PathVariable Long orderId,
//            @RequestParam(required = false) String damageReport,
//            @RequestParam(required = false) BigDecimal lateFee,
//            @RequestParam(required = false) String feedback) {
//        return rentalService.updateRentalDetails(orderId, damageReport, lateFee, feedback);
//    }
//
//    @PutMapping("/{orderId}/status")
//    public ResponseEntity<String> updateRentalOrderStatus(@PathVariable Long orderId, @RequestParam String newStatus) {
//        return rentalService.updateRentalOrderStatus(orderId, newStatus);
//    }
//    
//    @GetMapping("/driver/{driverId}/available-slots")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, date);
//    }
//}


//=======================NEW==============
package com.rental.controller;
import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.SuccessResponse;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rentals")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @PostMapping("/initiate")
    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
        return rentalService.initiateRentalOrder(request);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<RentalOrderDTO> getRentalOrderById(@PathVariable Long orderId) {
        return rentalService.getRentalOrderById(orderId);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(@PathVariable Long userId) {
        return rentalService.getRentalOrdersByUser(userId);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long driverId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
    }

    // NEW endpoint: Get consolidated available time slots across all drivers for a date range
    @GetMapping("/drivers/consolidated-available-slots")
    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
    }

    // This endpoint remains for specific driver's detailed schedule, possibly for admin or internal use.
    // It's not part of the primary user selection flow described.
    @GetMapping("/driver/{driverId}/available-slots-range")
    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
            @PathVariable Long driverId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
    }

    // This endpoint remains for manual/admin assignment or re-assignment
    @PostMapping("/{orderId}/assign-driver/{driverId}")
    public ResponseEntity<String> assignDriverToOrder(@PathVariable Long orderId, @PathVariable Long driverId) {
        return rentalService.assignDriverToOrder(orderId, driverId);
    }

    @PutMapping("/{orderId}/return")
    public ResponseEntity<String> returnRentalOrder(@PathVariable Long orderId) {
        return rentalService.returnRentalOrder(orderId);
    }

    @PutMapping("/{orderId}/details")
    public ResponseEntity<String> updateRentalDetails(
            @PathVariable Long orderId,
            @RequestParam(required = false) String damageReport,
            @RequestParam(required = false) BigDecimal lateFee,
            @RequestParam(required = false) String feedback) {
        return rentalService.updateRentalDetails(orderId, damageReport, lateFee, feedback);
    }

    @PutMapping("/{orderId}/status")
    public ResponseEntity<String> updateRentalOrderStatus(@PathVariable Long orderId, @RequestParam String newStatus) {
        return rentalService.updateRentalOrderStatus(orderId, newStatus);
    }
}