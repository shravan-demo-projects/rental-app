//package com.rental.service;
//
//import com.rental.dto.CartItemRequest;
//import com.rental.dto.MergeCartRequest;
//import org.springframework.http.ResponseEntity;
//
//public interface CartService {
//    ResponseEntity<String> addToCartForUser(CartItemRequest request);
//    ResponseEntity<String> addToCartForGuest(CartItemRequest request);
//    ResponseEntity<?> getCartItemsForUser(Long userId);
//    ResponseEntity<?> getCartItemsForGuest(String sessionId);
//    ResponseEntity<String> mergeCart(MergeCartRequest request);
//    ResponseEntity<String> updateCartItem(Long cartItemId, Integer newQuantity);
//    ResponseEntity<String> deleteCartItem(Long cartItemId);
//}


package com.rental.service;

import com.rental.dto.CartItemRequest;
import com.rental.dto.CartItemResponseDTO;
import com.rental.dto.MergeCartRequest;

import java.util.List;

public interface CartService {

    CartItemResponseDTO addToCartForUser(CartItemRequest request);

    CartItemResponseDTO addToCartForGuest(CartItemRequest request);

    List<CartItemResponseDTO> getCartItemsForUser(Long userId);

    List<CartItemResponseDTO> getCartItemsForGuest(String sessionId);

    void mergeCart(MergeCartRequest request);

    CartItemResponseDTO updateCartItem(Long cartItemId, Integer newQuantity);

    void deleteCartItem(Long cartItemId);
}
