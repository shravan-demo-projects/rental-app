package com.rental.repository;

import com.rental.entity.CartItem;
import com.rental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUser(User user);
    List<CartItem> findBySessionId(String sessionId);
    void deleteBySessionId(String sessionId);
}
