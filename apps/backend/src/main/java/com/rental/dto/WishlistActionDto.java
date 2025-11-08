package com.rental.dto;

import jakarta.validation.constraints.NotNull;

public class WishlistActionDto {
    @NotNull(message = "Product ID cannot be null")
    private Long productId;

    // Getter and Setter
    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }
}
