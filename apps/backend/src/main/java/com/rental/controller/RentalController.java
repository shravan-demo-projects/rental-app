//package com.rental.controller;

//
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.service.RentalService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/rental")
//public class RentalController {
//
//    @Autowired
//    private RentalService rentalService;
//
//    @PostMapping("/place")
//    public ResponseEntity<String> placeOrder(@Valid @RequestBody RentalOrderRequest request) {
//        return rentalService.initiateRentalOrder(request);
//    }
//
//    @GetMapping("/{orderId}")
//    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
//    public ResponseEntity<RentalOrderDTO> getOrderById(@PathVariable Long orderId) {
//        return rentalService.getRentalOrderById(orderId);
//    }
//
//    @GetMapping("/user/{userId}")
//    @PreAuthorize("hasRole('USER') and #userId == authentication.principal.id")
//    public ResponseEntity<List<RentalOrderDTO>> getUserOrders(@PathVariable Long userId) {
//        return rentalService.getRentalOrdersByUser(userId);
//    }
//
//    @GetMapping("/all")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<Map<String, Object>> getAllOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) Long driverId
//    ) {
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId);
//    }
//
//    @PutMapping("/{orderId}/status")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<String> updateOrderStatus(
//            @PathVariable Long orderId,
//            @RequestParam String newStatus) {
//        return rentalService.updateRentalOrderStatus(orderId, newStatus);
//    }
//
//    @PutMapping("/{orderId}/assign-driver/{driverId}")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<String> assignDriver(
//            @PathVariable Long orderId,
//            @PathVariable Long driverId) {
//        return rentalService.assignDriverToOrder(orderId, driverId);
//    }
//
//    @PutMapping("/{orderId}/return")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<String> returnOrder(@PathVariable Long orderId) {
//        return rentalService.returnRentalOrder(orderId);
//    }
//
//    @PutMapping("/{orderId}/details")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<String> updateRentalDetails(
//            @PathVariable Long orderId,
//            @RequestBody RentalOrderRequest request) {
//        return rentalService.updateRentalDetails(orderId, request.getDamageReport(), request.getLateFee(), request.getFeedback());
//    }
//}

//====================

package com.rental.controller;

import com.rental.dto.PaymentConfirmationRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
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

    @PostMapping("/{orderId}/confirm")
    public ResponseEntity<String> confirmRentalOrder(@PathVariable Long orderId, @RequestBody PaymentConfirmationRequest paymentRequest) {
        return rentalService.confirmRentalOrder(orderId, paymentRequest);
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
}