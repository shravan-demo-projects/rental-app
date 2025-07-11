package com.rental.dto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class CreateCheckoutSessionRequest {

    @Schema(description = "Amount in cents (e.g., 5000 = $50.00)", example = "5000",nullable = false)
    @Min(value = 1, message = "Amount must be greater than 0")
    private Long amount;

    @Schema(description = "User ID", example = "101",nullable = false)
    @NotBlank(message = "User ID is required")
    private String userId;

    @Schema(description = "Optional: override cancel URL", example = "https://rental-customer-test.netlify.app/paymentspage/cancel")
    private String cancelUrl;

	public Long getAmount() {
		return amount;
	}

	public void setAmount(Long amount) {
		this.amount = amount;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getCancelUrl() {
		return cancelUrl;
	}

	public void setCancelUrl(String cancelUrl) {
		this.cancelUrl = cancelUrl;
	}
}
