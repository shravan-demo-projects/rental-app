package com.rental.service;

import com.rental.dto.ProviderRegDTO;
import com.rental.entity.ProviderRegistration;
import com.rental.entity.ProviderRegistration.RegistrationStatus;
import com.rental.repository.ProviderRegistrationRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class ProviderRegistrationService {
	
	
    @Autowired
    private  ProviderRegistrationRepository registrationRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Transactional
    public ProviderRegistration submitRegistration(ProviderRegDTO request) {
        // Check if email already exists
        if (registrationRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered");
        }
        
        ProviderRegistration registration = new ProviderRegistration();
        registration.setFirstName(request.getFirstName());
        registration.setLastName(request.getLastName());
        registration.setEmail(request.getEmail());
        registration.setPhone(request.getPhone());
        registration.setBusinessName(request.getBusinessName());
        registration.setBusinessType(request.getBusinessType());
        registration.setLocation(request.getLocation());
        registration.setExperience(request.getExperience());
        registration.setStatus(RegistrationStatus.PENDING);
        
        ProviderRegistration saved = registrationRepository.save(registration);

        String fullName = registration.getFirstName() + " " + registration.getLastName();
        
        // Send confirmation email to provider
        emailService.sendRegistrationConfirmation(saved.getEmail(), null);
        
        // // Notify admin about new registration
        emailService.notifyAdminNewRegistration(fullName,saved.getEmail());
        
        return saved;
    }
    
    public List<ProviderRegistration> getAllRegistrations() {
        return registrationRepository.findAllByOrderBySubmittedDateDesc();
    }
    
    public List<ProviderRegistration> getRegistrationsByStatus(RegistrationStatus status) {
        return registrationRepository.findByStatus(status);
    }
    
    public ProviderRegistration getRegistrationById(Long id) {
        return registrationRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Registration not found"));
    }
    
    @Transactional
    public ProviderRegistration approveRegistration(Long id) {
        ProviderRegistration registration = getRegistrationById(id);
        
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new RuntimeException("Registration is not in pending status");
        }
        
        registration.setStatus(RegistrationStatus.APPROVED);
        registration.setReviewedDate(LocalDateTime.now());
        
        ProviderRegistration updated = registrationRepository.save(registration);
        
        // Send approval email to provider
        emailService.sendApprovalEmail(updated.getEmail(), null);
        
        return updated;
    }
    
    @Transactional
    public ProviderRegistration rejectRegistration(Long id, String reason) {
        ProviderRegistration registration = getRegistrationById(id);
        
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new RuntimeException("Registration is not in pending status");
        }
        
        registration.setStatus(RegistrationStatus.REJECTED);
        registration.setRejectionReason(reason);
        registration.setReviewedDate(LocalDateTime.now());
        
        ProviderRegistration updated = registrationRepository.save(registration);
        
        emailService.sendRejectionEmail(updated.getEmail());
        
        return updated;
    }
    
    public Map<String, Long> getRegistrationStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", registrationRepository.count());
        stats.put("pending", registrationRepository.countByStatus(RegistrationStatus.PENDING));
        stats.put("approved", registrationRepository.countByStatus(RegistrationStatus.APPROVED));
        stats.put("rejected", registrationRepository.countByStatus(RegistrationStatus.REJECTED));
        return stats;
    }
}
