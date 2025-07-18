package com.rental.serviceimpl;

import com.rental.dto.CartItemRequest;
import com.rental.dto.CartItemResponseDTO;
import com.rental.dto.MergeCartRequest;
import com.rental.entity.CartItem;
import com.rental.entity.Product;
import com.rental.entity.User;
import com.rental.globalexception.CartItemNotFoundException;
import com.rental.globalexception.GuestNotFoundException;
import com.rental.globalexception.InsufficientStockException;
import com.rental.globalexception.ProductNotFoundException;
import com.rental.globalexception.QuantityException;
import com.rental.globalexception.UserNotFoundException;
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
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        if (product.getAvailableQuantity() < request.getQuantity()) {
            throw new InsufficientStockException("Insufficient stock available");
        }

        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));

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
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        if (product.getAvailableQuantity() < request.getQuantity()) {
            throw new InsufficientStockException("Insufficient stock available");
        }

        if (request.getSessionId() == null) {
            throw new GuestNotFoundException("Session ID is required for guest cart");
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
        User user = userRepo.findById(userId).orElseThrow(() -> new UserNotFoundException("User not found"));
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
            throw new QuantityException("Quantity must be at least 1");
        }

        CartItem cartItem = cartItemRepo.findById(cartItemId)
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found"));

        Product product = cartItem.getProduct();
        int available = product.getAvailableQuantity() != null ? product.getAvailableQuantity() : 0;

        if (newQuantity > available) {
            throw new QuantityException("Only " + available + " items available for this product.");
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
