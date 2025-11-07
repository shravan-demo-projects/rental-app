package com.rental.repository;

import com.rental.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
    Optional<Wishlist> findByUserId(Long userId); // finds wishlist by user ID
    boolean existsByUserId(Long userId); // checks if a wishlist exists for a user
    
}
