package com.rental.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public class RecordPaymentRequest {

	@NotNull(message = "User ID is required")
    @Schema(description = "User ID", example = "101")
	@Positive(message = "User ID must be positive")
    private Long userId;

//    @Schema(description = "Amount in dollars", example = "40.00")
//    @NotNull(message = "Amount is required")
//    @DecimalMin(value = "0.01", inclusive = true, message = "Amount must be greater than 0")
//    private BigDecimal amount;


    @NotBlank(message = "Payment token is required")
    @Schema(description = "Stripe Session ID", example = "cs_test_a1B2c3D4")
    @Size(max = 255, message = "Payment token is too long")
    private String paymentToken;

//    @NotBlank(message = "Transaction ID is required")
//    @Schema(description = "Stripe Payment Intent ID", example = "pi_3Mx9D8A1bKZ")
//    private String transactionId;

    
//    @NotBlank(message = "PaymentMethod ID is required")
//    private String paymentMethodId;
    
    @NotEmpty(message = "Items are required")
    @Valid
    List<ItemRequest> items;

    private Boolean cardOnFileConsent;

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getPaymentToken() {
		return paymentToken;
	}

	public void setPaymentToken(String paymentToken) {
		this.paymentToken = paymentToken;
	}

	public List<ItemRequest> getItems() {
		return items;
	}

	public void setItems(List<ItemRequest> items) {
		this.items = items;
	}

	public Boolean getCardOnFileConsent() {
		return cardOnFileConsent;
	}

	public void setCardOnFileConsent(Boolean cardOnFileConsent) {
		this.cardOnFileConsent = cardOnFileConsent;
	}

	
}





//package com.rental.dto;
//import com.rental.enums.DeliveryOption;
//
//import io.swagger.v3.oas.annotations.media.Schema;
//import jakarta.persistence.Column;
//import jakarta.validation.constraints.*;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.LocalTime;
//
//public class RecordPaymentRequest {
//
//	@NotBlank(message = "User ID is required")
//    @Schema(description = "User ID", example = "101")
//    private Long userId;
//
//    @Schema(description = "Amount in dollars", example = "40.00")
//    @NotNull(message = "Amount is required")
//    @DecimalMin(value = "0.01", inclusive = true, message = "Amount must be greater than 0")
//    private BigDecimal amount;
//
//
//    @NotBlank(message = "Payment token is required")
//    @Schema(description = "Stripe Session ID", example = "cs_test_a1B2c3D4")
//    private String paymentToken;
//
//    @NotBlank(message = "Transaction ID is required")
//    @Schema(description = "Stripe Payment Intent ID", example = "pi_3Mx9D8A1bKZ")
//    private String transactionId;
//
//    @NotNull(message = "Rental date is required")
//    @Schema(description = "Rental start date", example = "2025-07-11")
//    private LocalDate rentalDate;
//
//    @NotNull(message = "Return date is required")
//    @Schema(description = "Return date", example = "2025-07-18")
//    private LocalDate returnDate;
//    
//    private String deliveryTimeSlotLabel;
//    
//    @NotNull(message = "Delivery option is required")
//    @Schema(description = "Delivery option (PICKUP or DELIVERY)")
//    private DeliveryOption deliveryOption;
//
//    @Schema(description = "Delivery address ID", example = "15")
//    private Long deliveryAddressId;
//    
//  @Schema(description = "StoreLocation ID", example = "15")
//  private Long storeLocationId;
//
//}
