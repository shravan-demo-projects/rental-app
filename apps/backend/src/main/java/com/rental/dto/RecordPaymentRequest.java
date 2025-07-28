package com.rental.dto;

import com.rental.enums.DeliveryOption;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class RecordPaymentRequest {

    @NotBlank(message = "User ID is required")
    @Schema(description = "User ID", example = "101")
    private String userId;

//    @NotNull(message = "Amount is required")
//    @Min(value = 1, message = "Amount must be greater than 0")
//    @Schema(description = "Amount in cents", example = "5000")
//    private Long amount;
    
    @Schema(description = "Amount in dollars", example = "40.00")
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", inclusive = true, message = "Amount must be greater than 0")
    private BigDecimal amount;


    @NotBlank(message = "Payment token is required")
    @Schema(description = "Stripe Session ID", example = "cs_test_a1B2c3D4")
    private String paymentToken;

    @NotBlank(message = "Transaction ID is required")
    @Schema(description = "Stripe Payment Intent ID", example = "pi_3Mx9D8A1bKZ")
    private String transactionId;

    @NotNull(message = "Rental date is required")
    @Schema(description = "Rental start date", example = "2025-07-11")
    private LocalDate rentalDate;

    @NotNull(message = "Return date is required")
    @Schema(description = "Return date", example = "2025-07-18")
    private LocalDate returnDate;
    @NotNull(message = "Delivery time slot is Required")
    private String deliveryTimeSlotLabel;
    
    @NotNull(message = "Delivery option is required")
    @Schema(description = "Delivery option (PICKUP or DELIVERY)")
    private DeliveryOption deliveryOption;

    @Schema(description = "Delivery address ID", example = "15")
    private Long deliveryAddressId;
    
    @Schema(description = "StoreLocation ID", example = "15")
    private Long storeLocationId;

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getPaymentToken() {
		return paymentToken;
	}

	public void setPaymentToken(String paymentToken) {
		this.paymentToken = paymentToken;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public void setTransactionId(String transactionId) {
		this.transactionId = transactionId;
	}

	public LocalDate getRentalDate() {
		return rentalDate;
	}

	public void setRentalDate(LocalDate rentalDate) {
		this.rentalDate = rentalDate;
	}

	public LocalDate getReturnDate() {
		return returnDate;
	}

	public void setReturnDate(LocalDate returnDate) {
		this.returnDate = returnDate;
	}

	public String getDeliveryTimeSlotLabel() {
		return deliveryTimeSlotLabel;
	}

	public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
		this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
	}

	public DeliveryOption getDeliveryOption() {
		return deliveryOption;
	}

	public void setDeliveryOption(DeliveryOption deliveryOption) {
		this.deliveryOption = deliveryOption;
	}

	public Long getDeliveryAddressId() {
		return deliveryAddressId;
	}

	public void setDeliveryAddressId(Long deliveryAddressId) {
		this.deliveryAddressId = deliveryAddressId;
	}

	public Long getStoreLocationId() {
		return storeLocationId;
	}

	public void setStoreLocationId(Long storeLocationId) {
		this.storeLocationId = storeLocationId;
	}
    
}
