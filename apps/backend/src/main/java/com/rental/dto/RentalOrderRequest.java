package com.rental.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.math.BigDecimal;

public class RentalOrderRequest {

    private Long userId;
    private String sessionId;

    @NotNull(message = "Delivery address ID is required")
    private Long deliveryAddressId;

    @NotNull(message = "Rental date is required")
    @FutureOrPresent(message = "Rental date must be today or in the future")
    private LocalDate rentalDate;

    @NotNull(message = "Return date is required")
    @Future(message = "Return date must be in the future")
    private LocalDate returnDate;
    
    // NEW FIELD
    private String deliveryOption; // e.g., "HOME_DELIVERY", "STORE_PICKUP

    private String damageReport;
    private BigDecimal lateFee;
    private String feedback;
    private Long driverId;

    public RentalOrderRequest() {
    }

    public RentalOrderRequest(Long userId, String sessionId, Long deliveryAddressId, LocalDate rentalDate, LocalDate returnDate) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.deliveryAddressId = deliveryAddressId;
        this.rentalDate = rentalDate;
        this.returnDate = returnDate;
    }

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getSessionId() {
		return sessionId;
	}

	public void setSessionId(String sessionId) {
		this.sessionId = sessionId;
	}

	public Long getDeliveryAddressId() {
		return deliveryAddressId;
	}

	public void setDeliveryAddressId(Long deliveryAddressId) {
		this.deliveryAddressId = deliveryAddressId;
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

	public String getDeliveryOption() {
		return deliveryOption;
	}

	public void setDeliveryOption(String deliveryOption) {
		this.deliveryOption = deliveryOption;
	}

	public String getDamageReport() {
		return damageReport;
	}

	public void setDamageReport(String damageReport) {
		this.damageReport = damageReport;
	}

	public BigDecimal getLateFee() {
		return lateFee;
	}

	public void setLateFee(BigDecimal lateFee) {
		this.lateFee = lateFee;
	}

	public String getFeedback() {
		return feedback;
	}

	public void setFeedback(String feedback) {
		this.feedback = feedback;
	}

	public Long getDriverId() {
		return driverId;
	}

	public void setDriverId(Long driverId) {
		this.driverId = driverId;
	}
}