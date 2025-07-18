package com.rental.dto;

import com.rental.enums.DeliveryOption;

import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public class RentalOrderRequest {
    @NotNull(message = "User ID is required for rental initiation.")
    private Long userId;

    @NotNull(message = "Rental date is required.")
    private LocalDate rentalDate;

    @NotNull(message = "Return date is required.")
    private LocalDate returnDate;
    
    @NotNull(message = "Rental start time is required.")
    private LocalTime rentalStartTime; // New field
    
    @NotNull(message = "Rental end time is required.")
    private LocalTime rentalEndTime;   // New field

    @NotNull(message = "Delivery option is required.")
    private DeliveryOption deliveryOption;

    private Long deliveryAddressId;

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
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

	public LocalTime getRentalStartTime() {
		return rentalStartTime;
	}

	public void setRentalStartTime(LocalTime rentalStartTime) {
		this.rentalStartTime = rentalStartTime;
	}

	public LocalTime getRentalEndTime() {
		return rentalEndTime;
	}

	public void setRentalEndTime(LocalTime rentalEndTime) {
		this.rentalEndTime = rentalEndTime;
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

}