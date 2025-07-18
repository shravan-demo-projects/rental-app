//package com.rental.service;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.enums.DeliveryOption;
//import org.springframework.http.ResponseEntity;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);
//
////    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
////        Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
////        LocalDate rentalDate, LocalDate returnDate, DeliveryOption deliveryOption, Long deliveryAddressId
////    );
//    
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
//            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime, // Added times
//            DeliveryOption deliveryOption, Long deliveryAddressId
//    );
//
//    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
//    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
//    ResponseEntity<Map<String, Object>> getAllRentalOrders(int page, int size, String sortBy, String direction, String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate);
//    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
//    ResponseEntity<String> returnRentalOrder(Long orderId);
//    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
//    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate date);
//}

//======================NEW===============

package com.rental.service;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.SuccessResponse;
import com.rental.enums.DeliveryOption; // Added import
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public interface RentalService {

    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);

    // This method is called internally after payment. It no longer takes selectedDriverId directly from request
    // as driver assignment happens *within* this method based on the final rental details.
    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime,
            DeliveryOption deliveryOption, Long deliveryAddressId
    );

    // New method for UI to get consolidated available time slots across all drivers for a date range
    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);

    // This method is for specific driver's detailed schedule, possibly for admin or internal use.
    // Not directly used in the primary user flow described.
    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);

    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);

    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);

    ResponseEntity<Map<String, Object>> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate);

    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId); // Existing manual assignment

    ResponseEntity<String> returnRentalOrder(Long orderId);

    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);

    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
    
    Map<LocalDate, List<Map<String, Object>>> getAllDriverAvailableTimeSlotsRange(LocalDate from, LocalDate to);

    // NEW METHOD: Returns a flattened list of all available time slots (timings only)
    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);



}