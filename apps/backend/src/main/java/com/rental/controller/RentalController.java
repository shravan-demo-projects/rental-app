//package com.rental.controller;
//
//import com.rental.dto.RentalOrderRequest;
//
//import com.rental.service.RentalService;
//
//import jakarta.validation.Valid;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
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
//        return rentalService.placeRentalOrder(request);
//    }
//}

 package com.rental.controller;

import com.rental.dto.RentalOrderRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.service.RentalService;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Assuming Spring Security for roles
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rental")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    /**
     * Endpoint to place a new rental order. Can be used by both logged-in users and guests.
     * The request body should include either userId or sessionId, and the deliveryAddressId.
     * Validation ensures rental dates are valid and delivery address is within service range.
     * @param request The RentalOrderRequest containing order details.
     * @return ResponseEntity indicating the outcome of the order placement.
     */
    @PostMapping("/place")
    public ResponseEntity<String> placeOrder(@Valid @RequestBody RentalOrderRequest request) {
        return rentalService.placeRentalOrder(request);
    }

    /**
     * Retrieves a single rental order by its ID.
     * Accessible by authenticated users (USER or ADMIN) who own the order or are admin.
     * @param orderId The ID of the rental order.
     * @return ResponseEntity containing the RentalOrderDTO or a not found status.
     */
    @GetMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')") // Adjust as per your security logic (e.g., check ownership)
    public ResponseEntity<RentalOrderDTO> getOrderById(@PathVariable Long orderId) {
        return rentalService.getRentalOrderById(orderId);
    }

    /**
     * Retrieves all rental orders for a specific user.
     * Accessible by authenticated users (USER) to view their own orders.
     * @param userId The ID of the user whose orders are being requested.
     * @return ResponseEntity containing a list of RentalOrderDTOs.
     */
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('USER') and #userId == authentication.principal.id") // Ensure user can only view their own orders
    public ResponseEntity<List<RentalOrderDTO>> getUserOrders(@PathVariable Long userId) {
        return rentalService.getRentalOrdersByUser(userId);
    }

    /**
     * Retrieves all rental orders with optional filtering and pagination.
     * This endpoint is typically for administrators.
     * @param page The page number (0-indexed).
     * @param size The number of items per page.
     * @param sortBy The field to sort by.
     * @param direction The sort direction (asc/desc).
     * @param status Optional: Filter by order status.
     * @param userId Optional: Filter by user ID.
     * @param driverId Optional: Filter by driver ID.
     * @return ResponseEntity containing a map with order list, current page, total items, and total pages.
     */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long driverId
    ) {
        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId);
    }

    /**
     * Updates the status of a rental order.
     * Typically for admin or automated system updates.
     * @param orderId The ID of the order to update.
     * @param newStatus The new status string.
     * @return ResponseEntity indicating success or failure.
     */
    @PutMapping("/{orderId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam String newStatus) {
        return rentalService.updateRentalOrderStatus(orderId, newStatus);
    }

    /**
     * Assigns a driver to a rental order.
     * This operation is typically performed by an administrator or dispatch system.
     * @param orderId The ID of the rental order.
     * @param driverId The ID of the driver to assign.
     * @return ResponseEntity indicating success or failure.
     */
    @PutMapping("/{orderId}/assign-driver/{driverId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> assignDriver(
            @PathVariable Long orderId,
            @PathVariable Long driverId) {
        return rentalService.assignDriverToOrder(orderId, driverId);
    }

    /**
     * Endpoint to mark a rental order as returned.
     * Calculates late fees and updates product quantities.
     * @param orderId The ID of the order being returned.
     * @return ResponseEntity indicating success or failure, including late fee details.
     */
    @PutMapping("/{orderId}/return")
    @PreAuthorize("hasRole('ADMIN')") // Can be extended to allow users to trigger return confirmation
    public ResponseEntity<String> returnOrder(@PathVariable Long orderId) {
        return rentalService.returnRentalOrder(orderId);
    }

    /**
     * Updates damage report, late fee, and feedback for a rental order.
     * @param orderId The ID of the order.
     * @param request The RentalOrderRequest containing updated details.
     * @return ResponseEntity indicating success or failure.
     */
    @PutMapping("/{orderId}/details")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> updateRentalDetails(
            @PathVariable Long orderId,
            @RequestBody RentalOrderRequest request) {
        return rentalService.updateRentalDetails(orderId, request.getDamageReport(), request.getLateFee(), request.getFeedback());
    }
}
