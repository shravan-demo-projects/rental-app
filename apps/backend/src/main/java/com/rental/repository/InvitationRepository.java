package com.rental.repository;

import com.rental.entity.Invitation;
import com.rental.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InvitationRepository extends JpaRepository<Invitation, Long> {
    Optional<Invitation> findByToken(String token);
    
    // NEW: reuse the latest ACTIVE invite if present (idempotent upsert behavior)
    Optional<Invitation> findFirstByEmailAndStatusOrderByCreatedAtDesc(String email, Invitation.Status status);

//	Optional<User> findByEmail(String email);

}
