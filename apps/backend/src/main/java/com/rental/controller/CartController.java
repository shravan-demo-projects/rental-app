//package com.rental.controller;
//
//import com.rental.dto.CartItemRequest;
//import com.rental.dto.MergeCartRequest;
//import com.rental.service.CartService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/cart")
//public class CartController {
//
//    @Autowired
//    private CartService cartService;
//
//    @PostMapping("/user/add")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<String> addToUserCart(@Valid @RequestBody CartItemRequest request) {
//        return cartService.addToCartForUser(request);
//    }
//
//    @GetMapping("/user/items")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<?> getUserCartItems(@RequestParam Long userId) {
//        return cartService.getCartItemsForUser(userId);
//    }
//
//    @PostMapping("/guest/add")
//    public ResponseEntity<String> addToGuestCart(@Valid @RequestBody CartItemRequest request) {
//        return cartService.addToCartForGuest(request);
//    }
//
//    @GetMapping("/guest/items")
//    public ResponseEntity<?> getGuestCartItems(@RequestParam String sessionId) {
//        return cartService.getCartItemsForGuest(sessionId);
//    }
//
//    @PostMapping("/merge")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<String> mergeCart(@RequestBody MergeCartRequest request) {
//        return cartService.mergeCart(request);
//    }
//
//    @PutMapping("/update/{cartItemId}")
//    public ResponseEntity<String> updateCartItem(@PathVariable Long cartItemId,
//                                                 @RequestBody CartItemRequest request) {
//        return cartService.updateCartItem(cartItemId, request.getQuantity());
//    }
//
//    @DeleteMapping("/delete/{cartItemId}")
//    public ResponseEntity<String> deleteCartItem(@PathVariable Long cartItemId) {
//        return cartService.deleteCartItem(cartItemId);
//    }
//}

//=========

package com.rental.controller;

import com.rental.dto.CartItemRequest;
import com.rental.dto.MergeCartRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @PostMapping("/user/add")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> addToUserCart(@Valid @RequestBody CartItemRequest request, HttpServletRequest httpRequest) {
        return ResponseBuilder.build(HttpStatus.CREATED, "Product added to user cart", cartService.addToCartForUser(request), httpRequest);
    }

    @GetMapping("/user/items")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> getUserCartItems(@RequestParam Long userId, HttpServletRequest httpRequest) {
        return ResponseBuilder.build(HttpStatus.OK, "User cart items fetched", cartService.getCartItemsForUser(userId), httpRequest);
    }

    @PostMapping("/guest/add")
    public ResponseEntity<SuccessResponse> addToGuestCart(@Valid @RequestBody CartItemRequest request, HttpServletRequest httpRequest) {
        return ResponseBuilder.build(HttpStatus.CREATED, "Product added to guest cart", cartService.addToCartForGuest(request), httpRequest);
    }

    @GetMapping("/guest/items")
    public ResponseEntity<SuccessResponse> getGuestCartItems(@RequestParam String sessionId, HttpServletRequest httpRequest) {
        return ResponseBuilder.build(HttpStatus.OK, "Guest cart items fetched", cartService.getCartItemsForGuest(sessionId), httpRequest);
    }

    @PostMapping("/merge")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> mergeCart(@RequestBody MergeCartRequest request, HttpServletRequest httpRequest) {
        cartService.mergeCart(request);
        return ResponseBuilder.build(HttpStatus.OK, "Cart merged successfully", null, httpRequest);
    }

    @PutMapping("/update/{cartItemId}")
    public ResponseEntity<SuccessResponse> updateCartItem(@PathVariable Long cartItemId,
                                                          @RequestBody CartItemRequest request,
                                                          HttpServletRequest httpRequest) {
        return ResponseBuilder.build(HttpStatus.OK, "Cart item updated successfully",
                cartService.updateCartItem(cartItemId, request.getQuantity()), httpRequest);
    }

    @DeleteMapping("/delete/{cartItemId}")
    public ResponseEntity<SuccessResponse> deleteCartItem(@PathVariable Long cartItemId, HttpServletRequest httpRequest) {
        cartService.deleteCartItem(cartItemId);
        return ResponseBuilder.build(HttpStatus.OK, "Cart item deleted successfully", null, httpRequest);
    }
}
