//package com.rental.controller;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import jakarta.validation.Valid;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.time.format.DateTimeFormatter; 
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
//import java.util.TreeSet;
//import java.util.stream.Collectors;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired
//    private RentalService rentalService;
//    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");
//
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
//    @GetMapping("/drivers/consolidated-available-slots")
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
//    }
//
//    @GetMapping("/driver/{driverId}/available-slots-range")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
//    }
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
//    @GetMapping("/available-timings")
//    public ResponseEntity<List<String>> getAvailableDriverTimings(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
//
//        List<Map<String, Object>> rawTimings = rentalService.getAllDriverAvailableTimings(fromDate, toDate);
//
//        Set<String> uniqueFormattedSlots = new TreeSet<>(
//            (s1, s2) -> {
//                LocalTime lt1 = LocalTime.parse(s1.substring(0, s1.indexOf(" - ")), TIME_FORMATTER);
//                LocalTime lt2 = LocalTime.parse(s2.substring(0, s2.indexOf(" - ")), TIME_FORMATTER);
//                return lt1.compareTo(lt2);
//            }
//        );
//
//        for (Map<String, Object> slot : rawTimings) {
//            LocalTime startTime = (LocalTime) slot.get("startTime");
//            LocalTime endTime = (LocalTime) slot.get("endTime");
//
//            String formattedSlot = startTime.format(TIME_FORMATTER) + " - " + endTime.format(TIME_FORMATTER);
//            uniqueFormattedSlots.add(formattedSlot);
//        }
//        return ResponseEntity.ok(uniqueFormattedSlots.stream().collect(Collectors.toList()));
//    }
//    
//    //==========================================
//    
//    @GetMapping("/available-delivery-time-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate
//    ) {
//        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
//    }
//}


//================================NEW ONE=================
//
//package com.rental.controller;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//import jakarta.validation.Valid;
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
//
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
//    }
//
//    @GetMapping("/drivers/consolidated-available-slots")
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
//    }
//
//    @GetMapping("/driver/{driverId}/available-slots-range")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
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
//    @GetMapping("/available-timings")
//    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
//        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
//    }
//
//    @GetMapping("/available-delivery-time-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
//    }
//}

package com.rental.controller;

import com.rental.dto.RentalOrderRequest;
import com.rental.dto.SuccessResponse;
import com.rental.enums.DeliveryOption;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rentals")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @PostMapping("/initiate")
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
        return rentalService.initiateRentalOrder(request);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<SuccessResponse> getRentalOrderById(@PathVariable Long orderId) {
        return rentalService.getRentalOrderById(orderId);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(@PathVariable Long userId) {
        return rentalService.getRentalOrdersByUser(userId);
    }

    @GetMapping
    public ResponseEntity<SuccessResponse> getAllRentalOrders(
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

    @GetMapping("/drivers/consolidated-available-slots")
    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
    }

    @GetMapping("/driver/{driverId}/available-slots-range")
    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
            @PathVariable Long driverId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
    }

    @PostMapping("/{orderId}/assign-driver/{driverId}")
    public ResponseEntity<SuccessResponse> assignDriverToOrder(@PathVariable Long orderId, @PathVariable Long driverId) {
        return rentalService.assignDriverToOrder(orderId, driverId);
    }

    @PutMapping("/{orderId}/return")
    public ResponseEntity<SuccessResponse> returnRentalOrder(@PathVariable Long orderId) {
        return rentalService.returnRentalOrder(orderId);
    }

    @PutMapping("/{orderId}/details")
    public ResponseEntity<SuccessResponse> updateRentalDetails(
            @PathVariable Long orderId,
            @RequestParam(required = false) String damageReport,
            @RequestParam(required = false) BigDecimal lateFee,
            @RequestParam(required = false) String feedback) {
        return rentalService.updateRentalDetails(orderId, damageReport, lateFee, feedback);
    }

    @PutMapping("/{orderId}/status")
    public ResponseEntity<SuccessResponse> updateRentalOrderStatus(@PathVariable Long orderId, @RequestParam String newStatus) {
        return rentalService.updateRentalOrderStatus(orderId, newStatus);
    }

    @GetMapping("/available-timings")
    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
    }

    @GetMapping("/available-delivery-time-slots")
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
    }

    // Optional: expose config update here as well
    @PutMapping("/slot-config")
    public ResponseEntity<SuccessResponse> updateConfig(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime start,
                                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime end,
                                                         @RequestParam Integer interval) {
        return rentalService.updateDeliverySlotConfig(start, end, interval);
    }
}