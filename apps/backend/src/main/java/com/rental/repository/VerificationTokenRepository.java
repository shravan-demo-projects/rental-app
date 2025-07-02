package com.rental.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;

@Repository
public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

	Optional<VerificationToken> findByToken(String token);

	void deleteByUser(User existingUser);

	Optional<VerificationToken> findByUser(User existingUser);

//	void deleteAllByUser(User user);

	void deleteByUserId(Long id);

	void deleteAllByUser(User user);


	

}
