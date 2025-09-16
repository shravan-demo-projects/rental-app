package com.rental.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class RentalOrderRequest {
	
    @NotNull(message = "User ID is required")
    private Long userId;
    
    private Boolean cardOnFileConsent;

    @NotEmpty(message = "At least one item is required")
    private List<ItemRequest> items;

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Boolean getCardOnFileConsent() {
		return cardOnFileConsent;
	}

	public void setCardOnFileConsent(Boolean cardOnFileConsent) {
		this.cardOnFileConsent = cardOnFileConsent;
	}

	public List<ItemRequest> getItems() {
		return items;
	}

	public void setItems(List<ItemRequest> items) {
		this.items = items;
	}
}
