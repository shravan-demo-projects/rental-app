//package com.rental.service;
//
//import com.rental.dto.RentalOrderRequest;
//import org.springframework.http.ResponseEntity;
//
//public interface RentalService {
//    ResponseEntity<String> placeRentalOrder(RentalOrderRequest request);
//}

 package com.rental.service;

import com.rental.dto.RentalOrderRequest;
import com.rental.dto.RentalOrderDTO; // New DTO for detailed order response
import com.rental.entity.RentalOrder;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Service interface for managing rental orders.
 */
public interface RentalService {

    /**
     * Places a new rental order, either for a user or a guest.
     * Validates cart, delivery address, and updates product quantities.
     * @param request The RentalOrderRequest containing order details.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> placeRentalOrder(RentalOrderRequest request);

    /**
     * Retrieves a single rental order by its ID.
     * @param orderId The ID of the rental order.
     * @return ResponseEntity containing the RentalOrderDTO or NOT_FOUND status.
     */
    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);

    /**
     * Retrieves all rental orders for a specific user.
     * @param userId The ID of the user.
     * @return ResponseEntity containing a list of RentalOrderDTOs.
     */
    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);

    /**
     * Retrieves all rental orders, with optional filtering and pagination.
     * This is typically for admin view.
     * @param page The page number (0-indexed).
     * @param size The number of items per page.
     * @param sortBy The field to sort by.
     * @param direction The sort direction (asc/desc).
     * @param status Optional: Filter by order status.
     * @param userId Optional: Filter by user ID.
     * @param driverId Optional: Filter by driver ID.
     * @return ResponseEntity containing a map with order list, current page, total items, and total pages.
     */
    ResponseEntity<Map<String, Object>> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId
    );

    /**
     * Updates the status of a rental order.
     * @param orderId The ID of the order to update.
     * @param newStatus The new status (e.g., "DELIVERED", "RETURNED", "CANCELLED").
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);

    /**
     * Assigns a driver to a rental order.
     * Checks driver availability for the rental period.
     * @param orderId The ID of the rental order.
     * @param driverId The ID of the driver to assign.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);

    /**
     * Handles the return of a rental order.
     * Sets the actual return date, calculates late fees if applicable,
     * and updates product quantities.
     * @param orderId The ID of the order being returned.
     * @return ResponseEntity indicating success or failure, including late fee if any.
     */
    ResponseEntity<String> returnRentalOrder(Long orderId);

    /**
     * Updates damage report and late fee for a rental order.
     * @param orderId The ID of the order.
     * @param damageReport The damage report string.
     * @param lateFee The late fee amount.
     * @param feedback Any customer feedback.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
}