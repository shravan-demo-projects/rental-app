//package com.rental.service;
//
//import com.rental.dto.PaymentConfirmationRequest;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import org.springframework.http.ResponseEntity;
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.Map;
//
//public interface RentalService {
//
//    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);
//
//    ResponseEntity<String> confirmRentalOrder(Long orderId, PaymentConfirmationRequest paymentRequest);
//
//    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
//
//    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
//
//    ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId);
//
//    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
//
//    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
//
//    ResponseEntity<String> returnRentalOrder(Long orderId);
//
//    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
//}


//=======================


package com.rental.service;

import com.rental.dto.PaymentConfirmationRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RentalService {
    ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request);
    ResponseEntity<String> confirmRentalOrder(Long orderId, PaymentConfirmationRequest paymentRequest);
    ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId);
    ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId);
    ResponseEntity<Map<String, Object>> getAllRentalOrders(int page, int size, String sortBy, String direction,
                                                          String status, Long userId, Long driverId,
                                                          LocalDate rentalDate, LocalDate returnDate);
    ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus);
    ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId);
    ResponseEntity<String> returnRentalOrder(Long orderId);
    ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback);
}