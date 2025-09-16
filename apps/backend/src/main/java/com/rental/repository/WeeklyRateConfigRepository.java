package com.rental.repository;

import com.rental.entity.User;
import com.rental.entity.WeeklyRateConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WeeklyRateConfigRepository extends JpaRepository<WeeklyRateConfig, Long> {
    boolean existsByIdNot(Long id);

	Optional<User> findTopByOrderByIdAsc();
}
