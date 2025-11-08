package com.rental.repository;

import com.rental.entity.RecoveryCode;
import com.rental.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecoveryCodeRepository extends JpaRepository<RecoveryCode, Long> {

    // we only care about codes not used yet
    List<RecoveryCode> findByUserAndUsedFalse(User user);
  

    int countByUserAndUsedFalse(User user);

    void deleteByUser(User user);
}
