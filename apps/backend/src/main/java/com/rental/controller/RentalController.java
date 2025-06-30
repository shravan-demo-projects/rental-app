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
@RequestMapping("/api/rentals")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    /**
     * Endpoint to initiate a rental order. This creates a DRAFT order.
     * A user or session ID is required.
     *
     * @param request The rental order request containing rental dates and delivery options.
     * @return A map with the generated orderId and total amount.
     */
    @PostMapping("/initiate")
    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
        return rentalService.initiateRentalOrder(request);
    }

    /**
     * Endpoint to confirm a DRAFT rental order after payment.
     * The client must provide a transaction ID and a secure payment token.
     *
     * @param orderId The ID of the DRAFT order to confirm.
     * @param paymentRequest The payment confirmation details from the client-side.
     * @return A success or failure message.
     */
    @PostMapping("/{orderId}/confirm")
    public ResponseEntity<String> confirmRentalOrder(@PathVariable Long orderId, @RequestBody PaymentConfirmationRequest paymentRequest) {
        return rentalService.confirmRentalOrder(orderId, paymentRequest);
    }

    /**
     * Endpoint to get a rental order by its ID.
     *
     * @param orderId The ID of the rental order.
     * @return The RentalOrderDTO.
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<RentalOrderDTO> getRentalOrderById(@PathVariable Long orderId) {
        return rentalService.getRentalOrderById(orderId);
    }

    /**
     * Endpoint to get all rental orders for a specific user.
     *
     * @param userId The ID of the user.
     * @return A list of rental orders for the user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(@PathVariable Long userId) {
        return rentalService.getRentalOrdersByUser(userId);
    }

    /**
     * Endpoint to retrieve all rental orders with advanced filtering, pagination, and sorting.
     *
     * @param page Page number (default: 0).
     * @param size Page size (default: 10).
     * @param sortBy Field to sort by (default: id).
     * @param direction Sort direction (asc/desc, default: asc).
     * @param status Filter by delivery status.
     * @param userId Filter by user ID.
     * @param driverId Filter by driver ID.
     * @param rentalDate Filter orders starting on or after this date.
     * @param returnDate Filter orders returning on or before this date.
     * @return A paginated list of rental orders.
     */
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

    /**
     * Endpoint to manually assign a driver to a HOME_DELIVERY order.
     * This is useful for orders with PENDING_DISPATCH status.
     *
     * @param orderId The ID of the order.
     * @param driverId The ID of the driver to assign.
     * @return A success or error message.
     */
    @PostMapping("/{orderId}/assign-driver/{driverId}")
    public ResponseEntity<String> assignDriverToOrder(@PathVariable Long orderId, @PathVariable Long driverId) {
        return rentalService.assignDriverToOrder(orderId, driverId);
    }

    /**
     * Endpoint to return a rental order and calculate late fees.
     *
     * @param orderId The ID of the order to return.
     * @return A success message including late fee details if applicable.
     */
    @PutMapping("/{orderId}/return")
    public ResponseEntity<String> returnRentalOrder(@PathVariable Long orderId) {
        return rentalService.returnRentalOrder(orderId);
    }

    /**
     * Endpoint to update rental order details like damage report and feedback after return.
     *
     * @param orderId The ID of the order.
     * @param damageReport The damage report string.
     * @param lateFee The late fee amount.
     * @param feedback The customer feedback.
     * @return A success message.
     */
    @PutMapping("/{orderId}/details")
    public ResponseEntity<String> updateRentalDetails(
            @PathVariable Long orderId,
            @RequestParam(required = false) String damageReport,
            @RequestParam(required = false) BigDecimal lateFee,
            @RequestParam(required = false) String feedback) {
        return rentalService.updateRentalDetails(orderId, damageReport, lateFee, feedback);
    }
}