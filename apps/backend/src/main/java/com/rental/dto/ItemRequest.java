package com.rental.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class ItemRequest {
	
    @NotNull(message = "Product ID is required")
    private Long productId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;

    @Size(min = 1, message = "One fulfillment entry per unit is required")
    private List<FulfillmentRequest> fulfillments;

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

	public List<FulfillmentRequest> getFulfillments() {
		return fulfillments;
	}

	public void setFulfillments(List<FulfillmentRequest> fulfillments) {
		this.fulfillments = fulfillments;
	}
}
