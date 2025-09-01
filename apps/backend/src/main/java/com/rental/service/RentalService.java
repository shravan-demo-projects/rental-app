package com.rental.service;

import com.rental.dto.*;
import com.rental.dto.SuccessResponse;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RentalService {

    // ===== Existing API =====
    ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request);

    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId,
            BigDecimal amountPaid,
            String sessionId,
            String paymentIntentId,
            String paymentMethodId,
            String stripeCustomerId,
            Boolean cardOnFileConsent,
            List<ItemRequest> items
    );

    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);

    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);

    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);

    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);

    ResponseEntity<SuccessResponse> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId,
            LocalDate rentalDate, LocalDate returnDate
    );

    ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus);

    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);

    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);

    Map<String, Object> generateReport(LocalDate startDate, LocalDate endDate, String status);

    ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId);
    ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId);
    ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId);
    ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId);
    ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId);
    ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId);

    ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId);

    RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate);

    void closeRentalOrder(Long orderId);
    ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId);

    // ===== Barcode-first additions =====
    ResponseEntity<SuccessResponse> getItemByBarcode(String code);

    ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request);

    ResponseEntity<SuccessResponse> scanDispatchByCode(String code);

    ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature);

    ResponseEntity<SuccessResponse> scanReturnByCode(String code);
    
    
//    ResponseEntity<SuccessResponse> scheduleReturnPickupByBarcode(String code, String slotLabel);


    // ===== Driver live location + ETA =====
//    ResponseEntity<SuccessResponse> updateDriverLocation(Long driverId, Double latitude, Double longitude);
//
//    ResponseEntity<SuccessResponse> computeEtaByBarcode(String code);

    // ===== Admin helpers =====
//    ResponseEntity<SuccessResponse> resendBarcodeEmailByCode(String code, String type);
}




//package com.rental.service;
//
//import com.rental.dto.*;
//import com.rental.dto.SuccessResponse;
//import org.springframework.http.ResponseEntity;
//import jakarta.validation.Valid;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    // ===== Existing API =====
//    ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request);
//
//    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId,
//            BigDecimal amountPaid,
//            String sessionId,
//            String paymentIntentId,
//            String paymentMethodId,
//            String stripeCustomerId,
//            Boolean cardOnFileConsent,
//            List<ItemRequest> items
//    );
//
//    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);
//
//    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId,
//            LocalDate rentalDate, LocalDate returnDate
//    );
//
//    ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus);
//
//    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);
//
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//
//    Map<String, Object> generateReport(LocalDate startDate, LocalDate endDate, String status);
//
//    ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId);
//
//    ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId);
//
//    RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate);
//
//    void closeRentalOrder(Long orderId);
//    ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId);
//
//    // ===== Barcode-first additions =====
//    ResponseEntity<SuccessResponse> getItemByBarcode(String code);
//
//    ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request);
//
//    ResponseEntity<SuccessResponse> scanDispatchByCode(String code);
//
//    ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature);
//
//    ResponseEntity<SuccessResponse> scanReturnByCode(String code);
//
//    // ===== Driver live location + ETA =====
//    ResponseEntity<SuccessResponse> updateDriverLocation(Long driverId, Double latitude, Double longitude);
//
//    ResponseEntity<SuccessResponse> computeEtaByBarcode(String code);
//
//    // ===== Admin helpers =====
////    ResponseEntity<SuccessResponse> resendBarcodeEmailByCode(String code, String type);
//}




//package com.rental.service;
//
//import com.rental.dto.*;
//import com.rental.dto.SuccessResponse;
//import org.springframework.http.ResponseEntity;
//import jakarta.validation.Valid;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request);
//
//    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId,
//            BigDecimal amountPaid,
//            String sessionId,
//            String paymentIntentId,
//            String paymentMethodId,  
//            String stripeCustomerId, 
//            Boolean cardOnFileConsent,
//            List<ItemRequest> items);
//
//
//    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);
//
//    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId,
//            LocalDate rentalDate, LocalDate returnDate);
//
//    ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus);
//
//    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);
//
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//
//    Map<String, Object> generateReport(LocalDate startDate, LocalDate endDate, String status);
//
//    ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId);
//
//    ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId);
//
//    RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate);
//
//    void closeRentalOrder(Long orderId);
//    ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId);
//}


//package com.rental.service;
//import com.rental.dto.ItemRequest;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.SuccessResponse;
//import org.springframework.http.ResponseEntity;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    ResponseEntity<SuccessResponse> initiateRentalOrder(RentalOrderRequest request);
//    Map<String, Object>   createAndConfirmRentalOrderAfterPayment(
//           Long userId,
//           BigDecimal amount,
//           String stripeSessionId,
//           String stripePaymentIntentId,
//           String paymentMethodId,
//           List<ItemRequest> items
//            
//    );
//    ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate);
//
//    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);
//
//    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<SuccessResponse> getAllRentalOrders(int page, int size, String sortBy, String direction,
//                                                       String status, Long userId, Long driverId,
//                                                       LocalDate rentalDate, LocalDate returnDate);
//
//    ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus);
//
//
//    List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to);
//
//    ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate);
//    
//    Map<String, Object> generateReport(LocalDate startDate,
//                                       LocalDate endDate,
//                                       String status);
//    ResponseEntity<SuccessResponse> dispatch     (Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markPickedUp (Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> startRental  (Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> markOverdue  (Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> returnRental (Long orderId, Long itemId);
//    ResponseEntity<SuccessResponse> cancelOrder  (Long orderId, Long itemId);
//
//
//    RentalOrderDTO  extendRentalOrder(Long orderId, LocalDate newReturnDate);
//    void            closeRentalOrder(Long orderId);
//    ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId);
//    ResponseEntity<SuccessResponse> assignDriverToItem(Long itemId, Long driverId);
//}