package com.rental.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreateCheckoutSessionRequest {

	@Schema(description = "Amount in dollars", example = "40.00")
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", inclusive = true, message = "Amount must be greater than 0")
	private BigDecimal amount;

    @Schema(description = "User ID", example = "101",nullable = false)
    @NotNull(message = "User ID is required")
    @Positive(message = "User ID must be positive")
    private Long userId;

    @Schema(description = "Optional: override cancel URL", example = "https://rental-customer-test.netlify.app/paymentspage/cancel")
    private String cancelUrl;

    private Boolean cardOnFileConsent;
    private String stripeCustomerId;
	public BigDecimal getAmount() {
		return amount;
	}
	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
	public Long getUserId() {
		return userId;
	}
	public void setUserId(Long userId) {
		this.userId = userId;
	}
	public String getCancelUrl() {
		return cancelUrl;
	}
	public void setCancelUrl(String cancelUrl) {
		this.cancelUrl = cancelUrl;
	}
	public Boolean getCardOnFileConsent() {
		return cardOnFileConsent;
	}
	public void setCardOnFileConsent(Boolean cardOnFileConsent) {
		this.cardOnFileConsent = cardOnFileConsent;
	}
	public String getStripeCustomerId() {
		return stripeCustomerId;
	}
	public void setStripeCustomerId(String stripeCustomerId) {
		this.stripeCustomerId = stripeCustomerId;
	}
    
}
