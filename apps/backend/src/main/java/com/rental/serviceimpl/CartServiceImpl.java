//package com.rental.serviceimpl;
//
//import com.rental.dto.CartItemRequest;
//import com.rental.dto.MergeCartRequest;
//import com.rental.entity.CartItem;
//import com.rental.entity.Product;
//import com.rental.entity.User;
//import com.rental.repository.CartItemRepository;
//import com.rental.repository.ProductRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.CartService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.Optional;
//
//@Service
//public class CartServiceImpl implements CartService {
//
//    @Autowired
//    private CartItemRepository cartItemRepo;
//
//    @Autowired
//    private ProductRepository productRepo;
//
//    @Autowired
//    private UserRepository userRepo;
//
//    @Override
//    public ResponseEntity<String> addToCartForUser(CartItemRequest request) {
//        Product product = productRepo.findById(request.getProductId())
//                .orElseThrow(() -> new RuntimeException("Product not found"));
//
//        if (product.getAvailableQuantity() < request.getQuantity()) {
//            throw new RuntimeException("Insufficient stock available");
//        }
//
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        CartItem cartItem = new CartItem();
//        cartItem.setProduct(product);
//        cartItem.setQuantity(request.getQuantity());
//        cartItem.setPrice(product.getFinalPrice());
//        cartItem.setTotalPrice(product.getFinalPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
//        cartItem.setUser(user);
//
//        cartItemRepo.save(cartItem);
//        return new ResponseEntity<>("Product added to user cart", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<String> addToCartForGuest(CartItemRequest request) {
//        Product product = productRepo.findById(request.getProductId())
//                .orElseThrow(() -> new RuntimeException("Product not found"));
//
//        if (product.getAvailableQuantity() < request.getQuantity()) {
//            throw new RuntimeException("Insufficient stock available");
//        }
//
//        if (request.getSessionId() == null) {
//            return ResponseEntity.badRequest().body("Session ID is required for guest cart");
//        }
//
//        CartItem cartItem = new CartItem();
//        cartItem.setProduct(product);
//        cartItem.setQuantity(request.getQuantity());
//        cartItem.setPrice(product.getFinalPrice());
//        cartItem.setTotalPrice(product.getFinalPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
//        cartItem.setSessionId(request.getSessionId());
//
//        cartItemRepo.save(cartItem);
//        return new ResponseEntity<>("Product added to guest cart", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<?> getCartItemsForUser(Long userId) {
//        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
//        return ResponseEntity.ok(cartItemRepo.findByUser(user));
//    }
//
//    @Override
//    public ResponseEntity<?> getCartItemsForGuest(String sessionId) {
//        return ResponseEntity.ok(cartItemRepo.findBySessionId(sessionId));
//    }
//
//    @Override
//    public ResponseEntity<String> mergeCart(MergeCartRequest request) {
//        User user = userRepo.findById(request.getUserId()).orElseThrow(() -> new RuntimeException("User not found"));
//        List<CartItem> sessionCartItems = cartItemRepo.findBySessionId(request.getSessionId());
//        List<CartItem> userCartItems = cartItemRepo.findByUser(user);
//
//        for (CartItem sessionItem : sessionCartItems) {
//            Optional<CartItem> existing = userCartItems.stream()
//                    .filter(item -> item.getProduct().getId().equals(sessionItem.getProduct().getId()))
//                    .findFirst();
//
//            if (existing.isPresent()) {
//                CartItem item = existing.get();
//                item.setQuantity(item.getQuantity() + sessionItem.getQuantity());
//                item.setTotalPrice(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
//                cartItemRepo.save(item);
//            } else {
//                sessionItem.setUser(user);
//                sessionItem.setSessionId(null);
//                cartItemRepo.save(sessionItem);
//            }
//        }
//
//        cartItemRepo.deleteBySessionId(request.getSessionId());
//        return new ResponseEntity<>("Cart merged successfully", HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<String> updateCartItem(Long cartItemId, Integer newQuantity) {
//        if (newQuantity < 1) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Quantity must be at least 1");
//        }
//
//        CartItem cartItem = cartItemRepo.findById(cartItemId)
//                .orElseThrow(() -> new RuntimeException("Cart item not found"));
//
//        Product product = cartItem.getProduct();
//        int available = product.getAvailableQuantity() != null ? product.getAvailableQuantity() : 0;
//
//        if (newQuantity > available) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Only " + available + " items available for this product.");
//        }
//
//        cartItem.setQuantity(newQuantity);
//        cartItem.setTotalPrice(cartItem.getPrice().multiply(BigDecimal.valueOf(newQuantity)));
//        cartItemRepo.save(cartItem);
//
//        return ResponseEntity.ok("Cart item updated successfully");
//    }
//
//    @Override
//    public ResponseEntity<String> deleteCartItem(Long cartItemId) {
//        if (!cartItemRepo.existsById(cartItemId)) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Cart item not found");
//        }
//
//        cartItemRepo.deleteById(cartItemId);
//        return ResponseEntity.ok("Cart item deleted successfully");
//    }
//}

//===============

package com.rental.serviceimpl;

import com.rental.dto.CartItemRequest;
import com.rental.dto.CartItemResponseDTO;
import com.rental.dto.MergeCartRequest;
import com.rental.entity.CartItem;
import com.rental.entity.Product;
import com.rental.entity.User;
import com.rental.repository.CartItemRepository;
import com.rental.repository.ProductRepository;
import com.rental.repository.UserRepository;
import com.rental.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl implements CartService {

    @Autowired
    private CartItemRepository cartItemRepo;

    @Autowired
    private ProductRepository productRepo;

    @Autowired
    private UserRepository userRepo;

    private CartItemResponseDTO convertToDTO(CartItem item) {
        return new CartItemResponseDTO(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getPrice(),
                item.getQuantity(),
                item.getTotalPrice()
        );
    }

    @Override
    public CartItemResponseDTO addToCartForUser(CartItemRequest request) {
        Product product = productRepo.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getAvailableQuantity() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock available");
        }

        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setQuantity(request.getQuantity());
        cartItem.setPrice(product.getFinalPrice());
        cartItem.setTotalPrice(product.getFinalPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
        cartItem.setUser(user);

        CartItem savedItem = cartItemRepo.save(cartItem);
        return convertToDTO(savedItem);
    }

    @Override
    public CartItemResponseDTO addToCartForGuest(CartItemRequest request) {
        Product product = productRepo.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getAvailableQuantity() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock available");
        }

        if (request.getSessionId() == null) {
            throw new RuntimeException("Session ID is required for guest cart");
        }

        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setQuantity(request.getQuantity());
        cartItem.setPrice(product.getFinalPrice());
        cartItem.setTotalPrice(product.getFinalPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
        cartItem.setSessionId(request.getSessionId());

        CartItem savedItem = cartItemRepo.save(cartItem);
        return convertToDTO(savedItem);
    }

    @Override
    public List<CartItemResponseDTO> getCartItemsForUser(Long userId) {
        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        return cartItemRepo.findByUser(user).stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    @Override
    public List<CartItemResponseDTO> getCartItemsForGuest(String sessionId) {
        return cartItemRepo.findBySessionId(sessionId).stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    @Override
    public void mergeCart(MergeCartRequest request) {
        User user = userRepo.findById(request.getUserId()).orElseThrow(() -> new RuntimeException("User not found"));
        List<CartItem> sessionCartItems = cartItemRepo.findBySessionId(request.getSessionId());
        List<CartItem> userCartItems = cartItemRepo.findByUser(user);

        for (CartItem sessionItem : sessionCartItems) {
            Optional<CartItem> existing = userCartItems.stream()
                    .filter(item -> item.getProduct().getId().equals(sessionItem.getProduct().getId()))
                    .findFirst();

            if (existing.isPresent()) {
                CartItem item = existing.get();
                item.setQuantity(item.getQuantity() + sessionItem.getQuantity());
                item.setTotalPrice(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                cartItemRepo.save(item);
            } else {
                sessionItem.setUser(user);
                sessionItem.setSessionId(null);
                cartItemRepo.save(sessionItem);
            }
        }

        cartItemRepo.deleteBySessionId(request.getSessionId());
    }

    @Override
    public CartItemResponseDTO updateCartItem(Long cartItemId, Integer newQuantity) {
        if (newQuantity < 1) {
            throw new RuntimeException("Quantity must be at least 1");
        }

        CartItem cartItem = cartItemRepo.findById(cartItemId)
                .orElseThrow(() -> new RuntimeException("Cart item not found"));

        Product product = cartItem.getProduct();
        int available = product.getAvailableQuantity() != null ? product.getAvailableQuantity() : 0;

        if (newQuantity > available) {
            throw new RuntimeException("Only " + available + " items available for this product.");
        }

        cartItem.setQuantity(newQuantity);
        cartItem.setTotalPrice(cartItem.getPrice().multiply(BigDecimal.valueOf(newQuantity)));
        return convertToDTO(cartItemRepo.save(cartItem));
    }

    @Override
    public void deleteCartItem(Long cartItemId) {
        if (!cartItemRepo.existsById(cartItemId)) {
            throw new RuntimeException("Cart item not found");
        }

        cartItemRepo.deleteById(cartItemId);
    }
}
