package com.rental.controller;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.StorePaymentRequest;
import com.rental.dto.SuccessResponse;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
    @PostMapping("/store-payment")
    public ResponseEntity<SuccessResponse> recordStorePayment(
            @Valid @RequestBody StorePaymentRequest req) {

        Map<String, Object> result = rentalService.recordStorePayment(
            req.getOrderId(),
            req.getAmount(),
            req.getPaymentMethod()
        );
        return ResponseBuilder.build(
        		
            HttpStatus.OK,
            "Store payment recorded",
            result
        );
    }

    @GetMapping("/reports")
    public ResponseEntity<SuccessResponse> getReports(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status) {

        Map<String, Object> report = rentalService.generateReport(startDate, endDate, status);
        return ResponseBuilder.build(
            HttpStatus.OK,
            "Report generated",
            report
        );
    }

    @PostMapping("/{orderId}/extend")
    public ResponseEntity<SuccessResponse> extendOrder(
            @PathVariable Long orderId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {

        RentalOrderDTO dto = rentalService.extendRentalOrder(orderId, newReturnDate);
        return ResponseBuilder.build(
            HttpStatus.OK,
            "Order extended",
            dto
        );
    }

    @PutMapping("/{orderId}/close")
    public ResponseEntity<SuccessResponse> closeOrder(@PathVariable Long orderId) {
        rentalService.closeRentalOrder(orderId);
        return ResponseBuilder.build(
            HttpStatus.OK,
            "Order closed",
            null
        );
    }
    
    @PutMapping("/{orderId}/dispatch")
    public ResponseEntity<SuccessResponse> dispatchOrder(@PathVariable Long orderId) {
        return rentalService.dispatchOrder(orderId);
    }

    @PutMapping("/{orderId}/delivered")
    public ResponseEntity<SuccessResponse> markDelivered(@PathVariable Long orderId) {
        return rentalService.markDelivered(orderId);
    }

    @PutMapping("/{orderId}/picked-up")
    public ResponseEntity<SuccessResponse> markPickedUp(@PathVariable Long orderId) {
        return rentalService.markPickedUp(orderId);
    }

    @PutMapping("/{orderId}/start-rental")
    public ResponseEntity<SuccessResponse> startRental(@PathVariable Long orderId) {
        return rentalService.startRental(orderId);
    }

    @PutMapping("/{orderId}/mark-overdue")
    public ResponseEntity<SuccessResponse> markOverdue(@PathVariable Long orderId) {
        return rentalService.markOverdue(orderId);
    }

    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<SuccessResponse> cancelOrder(@PathVariable Long orderId) {
        return rentalService.cancelOrder(orderId);
    }

    
}