package com.rental.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public class RecordPaymentRequest {

	@NotNull(message = "User ID is required")
    @Schema(description = "User ID", example = "101")
	@Positive(message = "User ID must be positive")
    private Long userId;

    @NotBlank(message = "Payment token is required")
    @Schema(description = "Stripe Session ID", example = "cs_test_a1B2c3D4")
    @Size(max = 255, message = "Payment token is too long")
    private String paymentToken;
    
    @NotEmpty(message = "Items are required")
    @Valid
    List<ItemRequest> items;

    private Boolean cardOnFileConsent;

	private String couponCode;
	
	private BigDecimal discountAmount;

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

	public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }
    
    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }
}