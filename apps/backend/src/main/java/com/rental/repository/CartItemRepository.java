package com.rental.repository;

import com.rental.entity.CartItem;
import com.rental.entity.Product;
import com.rental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUser(User user);
    List<CartItem> findBySessionId(String sessionId);
    void deleteBySessionId(String sessionId);
	void deleteByUser(User user);
	
	Optional<CartItem> findByUserAndProduct(User user, Product product);
}
