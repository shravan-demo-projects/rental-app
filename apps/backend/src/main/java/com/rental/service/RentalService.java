package com.rental.service;

import com.amazonaws.Response;
import com.rental.dto.*;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface RentalService {
	
    ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request);

    Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId,
            BigDecimal amountPaid,
            String sessionId,
            String paymentIntentId,
            String paymentMethodId,
            String stripeCustomerId,
            Boolean cardOnFileConsent,
            List<ItemRequest> items,
            String couponCode,
            BigDecimal discountAmount
    );

    ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId);

    ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId);

//     ResponseEntity<SuccessResponse> getRentalOrderItemsByStore(Long storeId, String storeName);

    public ResponseEntity<SuccessResponse> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, String userName,
            LocalDate rentalDate, LocalDate returnDate);

    ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId);

    RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate);
    
    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId);

    ResponseEntity<SuccessResponse> getItemByBarcode(String code);

    ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request);

    ResponseEntity<SuccessResponse> scanDispatchByCode(String code);

    ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature);

    ResponseEntity<SuccessResponse> scanReturnByCode(String code);

	ResponseEntity<SuccessResponse> getRentalItemByItemId(Long itemId);

	// ResponseEntity<SuccessResponse> getRentalItemByOrderAndItem(Long orderId, Long itemId);
        // ResponseEntity<SuccessResponse> getRentalOrdersByStoreName(String storeName);
    
}