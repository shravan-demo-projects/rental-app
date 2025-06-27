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
