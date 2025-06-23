package com.rental.serviceimpl;

import com.rental.dto.RentalOrderRequest;
import com.rental.entity.*;
import com.rental.repository.*;
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class RentalServiceImpl implements RentalService {

    @Autowired
    private CartItemRepository cartItemRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private ProductRepository productRepo;

    @Autowired
    private RentalOrderRepository rentalOrderRepo;

    @Autowired
    private RentalOrderItemRepository rentalOrderItemRepo;

    @Override
    public ResponseEntity<String> placeRentalOrder(RentalOrderRequest request) {
        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) {
            return ResponseEntity.badRequest().body("Cart is empty");
        }

        BigDecimal totalCost = cartItems.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setRentalDate(LocalDate.now());
        order.setReturnDate(request.getReturnDate());
        order.setTotalCost(totalCost);
        order.setStatus("PENDING");

        rentalOrderRepo.save(order);

        for (CartItem item : cartItems) {
            RentalOrderItem orderItem = new RentalOrderItem();
            orderItem.setRentalOrder(order);
            orderItem.setProduct(item.getProduct());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setRentalPrice(item.getTotalPrice());
            rentalOrderItemRepo.save(orderItem);

            Product product = item.getProduct();
            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);
        }

        cartItemRepo.deleteByUser(user);

        return new ResponseEntity<>("Rental order placed successfully", HttpStatus.CREATED);
    }
}
