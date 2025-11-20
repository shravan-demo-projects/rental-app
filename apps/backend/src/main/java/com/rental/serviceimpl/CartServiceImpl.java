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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl implements CartService {

    private static final Logger log = LoggerFactory.getLogger(CartServiceImpl.class);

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

        Optional<CartItem> existingOpt = cartItemRepo.findByUserAndProduct(user, product);

        if (existingOpt.isPresent()) {
            CartItem existing = existingOpt.get();
            int newQty = existing.getQuantity() + request.getQuantity();

            if (newQty > (product.getAvailableQuantity() != null ? product.getAvailableQuantity() : 0)) {
                throw new InsufficientStockException("Insufficient stock available");
            }

            existing.setQuantity(newQty);
            existing.setTotalPrice(existing.getPrice().multiply(BigDecimal.valueOf(newQty)));
            return convertToDTO(cartItemRepo.save(existing));
        } else {
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(product.getPrice());
            cartItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItem.setUser(user);

            CartItem savedItem = cartItemRepo.save(cartItem);
            return convertToDTO(savedItem);
        }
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

        // Find existing session item(s) for same product and session
        List<CartItem> existingSessionItems = cartItemRepo.findBySessionId(request.getSessionId())
                .stream()
                .filter(ci -> ci.getProduct().getId().equals(product.getId()))
                .collect(Collectors.toList());

        if (!existingSessionItems.isEmpty()) {
            CartItem existing = existingSessionItems.get(0);
            int newQty = existing.getQuantity() + request.getQuantity();

            if (newQty > (product.getAvailableQuantity() != null ? product.getAvailableQuantity() : 0)) {
                throw new InsufficientStockException("Insufficient stock available");
            }

            existing.setQuantity(newQty);
            existing.setTotalPrice(existing.getPrice().multiply(BigDecimal.valueOf(newQty)));
            CartItem saved = cartItemRepo.save(existing);

            // Delete any duplicate session rows beyond the first (cleanup)
            if (existingSessionItems.size() > 1) {
                for (int i = 1; i < existingSessionItems.size(); i++) {
                    cartItemRepo.delete(existingSessionItems.get(i));
                }
            }

            return convertToDTO(saved);
        } else {
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(product.getPrice());
            cartItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItem.setSessionId(request.getSessionId());

            CartItem savedItem = cartItemRepo.save(cartItem);
            return convertToDTO(savedItem);
        }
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
    @Transactional
    public void mergeCart(MergeCartRequest request) {
        if (request == null || request.getSessionId() == null || request.getUserId() == null) {
            throw new IllegalArgumentException("sessionId and userId are required for merge");
        }

        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<CartItem> sessionCartItems = cartItemRepo.findBySessionId(request.getSessionId());
        log.info("mergeCart: found {} session items for session {}", sessionCartItems.size(), request.getSessionId());

        if (sessionCartItems.isEmpty()) {
            // nothing to do, safe to return (and ensure cleanup)
            cartItemRepo.deleteBySessionId(request.getSessionId());
            return;
        }

        // Aggregate quantities by product id
        Map<Long, Integer> sessionQtyByProduct = new HashMap<>();
        Map<Long, CartItem> sampleSessionItemByProduct = new HashMap<>();

        for (CartItem s : sessionCartItems) {
            Long pid = s.getProduct().getId();
            sessionQtyByProduct.put(pid, sessionQtyByProduct.getOrDefault(pid, 0) + s.getQuantity());
            sampleSessionItemByProduct.putIfAbsent(pid, s);
        }

        for (Map.Entry<Long, Integer> entry : sessionQtyByProduct.entrySet()) {
            Long productId = entry.getKey();
            Integer totalSessionQty = entry.getValue();

            Product product = productRepo.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found while merging cart"));

            Optional<CartItem> existingOpt = cartItemRepo.findByUserAndProduct(user, product);

            if (existingOpt.isPresent()) {
                CartItem existing = existingOpt.get();
                int oldQty = existing.getQuantity();
                int newQty = oldQty + totalSessionQty;

                // Enforce available stock cap (optional business rule)
                Integer available = product.getAvailableQuantity() == null ? 0 : product.getAvailableQuantity();
                if (newQty > available) {
                    newQty = available; // cap or decide to throw
                }

                existing.setQuantity(newQty);
                existing.setTotalPrice(existing.getPrice().multiply(BigDecimal.valueOf(newQty)));
                cartItemRepo.save(existing);

                log.debug("mergeCart: updated existing cart item (productId={}, oldQty={}, addQty={}, newQty={})",
                        productId, oldQty, totalSessionQty, newQty);
            } else {
                CartItem newItem = new CartItem();
                newItem.setProduct(product);
                newItem.setUser(user);

                int qtyToSet = totalSessionQty;
                Integer available = product.getAvailableQuantity() == null ? 0 : product.getAvailableQuantity();
                if (qtyToSet > available) qtyToSet = available; // cap if needed

                newItem.setQuantity(qtyToSet);
                newItem.setPrice(product.getPrice());
                newItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(qtyToSet)));
                newItem.setSessionId(null);
                cartItemRepo.save(newItem);

                log.debug("mergeCart: created new cart item for user (productId={}, qty={})", productId, qtyToSet);
            }
        }

        // Cleanup original session rows
        cartItemRepo.deleteBySessionId(request.getSessionId());
        log.info("mergeCart: finished and deleted session items for session {}", request.getSessionId());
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
