package com.rental.service;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.enums.DeliveryOption;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RentalService {
    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);

    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
        Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
        LocalDate rentalDate, LocalDate returnDate, DeliveryOption deliveryOption, Long deliveryAddressId
    );

    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
    ResponseEntity<Map<String, Object>> getAllRentalOrders(int page, int size, String sortBy, String direction, String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate);
    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
    ResponseEntity<String> returnRentalOrder(Long orderId);
    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
}