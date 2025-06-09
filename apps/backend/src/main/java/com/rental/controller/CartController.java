package com.rental.controller;

import com.rental.dto.CartItemRequest;
import com.rental.dto.MergeCartRequest;
import com.rental.service.CartService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @PostMapping("/user/add")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> addToUserCart(@Valid @RequestBody CartItemRequest request) {
        return cartService.addToCartForUser(request);
    }

    @GetMapping("/user/items")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> getUserCartItems(@RequestParam Long userId) {
        return cartService.getCartItemsForUser(userId);
    }

    @PostMapping("/guest/add")
    public ResponseEntity<String> addToGuestCart(@Valid @RequestBody CartItemRequest request) {
        return cartService.addToCartForGuest(request);
    }

    @GetMapping("/guest/items")
    public ResponseEntity<?> getGuestCartItems(@RequestParam String sessionId) {
        return cartService.getCartItemsForGuest(sessionId);
    }

    @PostMapping("/merge")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> mergeCart(@RequestBody MergeCartRequest request) {
        return cartService.mergeCart(request);
    }

    @PutMapping("/update/{cartItemId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> updateCartItem(@PathVariable Long cartItemId,
                                                 @RequestBody CartItemRequest request) {
        return cartService.updateCartItem(cartItemId, request.getQuantity());
    }

    @DeleteMapping("/delete/{cartItemId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<String> deleteCartItem(@PathVariable Long cartItemId) {
        return cartService.deleteCartItem(cartItemId);
    }
}
