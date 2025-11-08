package com.rental.repository;

import com.rental.entity.ProviderRegistration;
import com.rental.entity.ProviderRegistration.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProviderRegistrationRepository extends JpaRepository<ProviderRegistration, Long> {
    
    List<ProviderRegistration> findByStatus(RegistrationStatus status);
    
    List<ProviderRegistration> findAllByOrderBySubmittedDateDesc();
    
    Optional<ProviderRegistration> findByEmail(String email);
    
    long countByStatus(RegistrationStatus status);
}