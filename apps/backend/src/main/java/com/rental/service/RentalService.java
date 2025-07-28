//package com.rental.service;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.enums.DeliveryOption;
//import org.springframework.http.ResponseEntity;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);
//
//    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
//            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime,
//            DeliveryOption deliveryOption, Long deliveryAddressId
//    );
//
//    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
//
//    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate);
//
//    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
//
//    ResponseEntity<String> returnRentalOrder(Long orderId);
//
//    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
//
//    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
//
//    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);
//
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval);
//}


//===================================NEW==============
//
//package com.rental.service;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.enums.DeliveryOption;
//import org.springframework.http.ResponseEntity;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);
//
//    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId,
//            BigDecimal amountPaid,
//            String stripeSessionId,
//            String stripePaymentIntentId,
//            LocalDate rentalDate,
//            LocalDate returnDate,
//            String deliveryTimeSlotLabel,        
//            DeliveryOption deliveryOption,
//            Long deliveryAddressId
//    );
//
//    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
//
//    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate);
//
//    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
//
//    ResponseEntity<String> returnRentalOrder(Long orderId);
//
//    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
//
//    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
//
//    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);
//
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> updateDeliverySlotConfig(java.time.LocalTime startTime, java.time.LocalTime endTime, Integer slotInterval);
//}

package com.rental.service;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.SuccessResponse;
import com.rental.enums.DeliveryOption;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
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

    ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval);
}
