package com.rental.service;

import com.rental.dto.CartItemRequest;
import com.rental.dto.MergeCartRequest;
import org.springframework.http.ResponseEntity;

public interface CartService {
    ResponseEntity<String> addToCartForUser(CartItemRequest request);
    ResponseEntity<String> addToCartForGuest(CartItemRequest request);
    ResponseEntity<?> getCartItemsForUser(Long userId);
    ResponseEntity<?> getCartItemsForGuest(String sessionId);
    ResponseEntity<String> mergeCart(MergeCartRequest request);
    ResponseEntity<String> updateCartItem(Long cartItemId, Integer newQuantity);
    ResponseEntity<String> deleteCartItem(Long cartItemId);
}
