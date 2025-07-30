package com.rental.service;

import com.rental.dto.RentalOrderRequest;
import com.rental.dto.SuccessResponse;
import com.rental.enums.DeliveryOption;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RentalService {

    ResponseEntity<SuccessResponse> initiateRentalOrder(RentalOrderRequest request);

    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
            LocalDate rentalDate, LocalDate returnDate, String deliveryTimeSlotLabel,
            DeliveryOption deliveryOption, Long deliveryAddressId,Long storeLocationId);

    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);

    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);

    ResponseEntity<SuccessResponse> assignDriverToOrder(Long orderId, Long driverId);

    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);

    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);

    ResponseEntity<SuccessResponse> getAllRentalOrders(int page, int size, String sortBy, String direction,
                                                       String status, Long userId, Long driverId,
                                                       LocalDate rentalDate, LocalDate returnDate);

    ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus);

    ResponseEntity<SuccessResponse> returnRentalOrder(Long orderId);

    ResponseEntity<SuccessResponse> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);

    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);

    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
}
