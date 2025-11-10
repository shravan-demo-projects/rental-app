package com.rental.controller;
// import com.rental.dto.ResponseBuilder;
// import com.rental.dto.ProviderRegDTO;
import com.rental.entity.ProviderRegistration;
import com.rental.entity.ProviderRegistration.RegistrationStatus;
import com.rental.repository.ProviderRegistrationRepository;
import com.rental.service.ProviderRegistrationService;
import com.rental.service.EmailService; // added import
import lombok.RequiredArgsConstructor;
// import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/provider-registrations")
@CrossOrigin(origins = "*")
public class AdmnProviderRegController {

    @Autowired
    private ProviderRegistrationService registrationService;

    @Autowired
    private EmailService emailService; // injected service

    @Autowired
    private ProviderRegistrationRepository registrationRepository;

    @GetMapping("/getallregistrations")
    public ResponseEntity<List<ProviderRegistration>> getAllRegistrations() {
        List<ProviderRegistration> registrations = registrationService.getAllRegistrations();
        return ResponseEntity.ok(registrations);
    }
    @GetMapping("/status/{status}")
    public ResponseEntity<List<ProviderRegistration>> getRegistrationsByStatus(
            @PathVariable RegistrationStatus status) {
        List<ProviderRegistration> registrations = registrationService.getRegistrationsByStatus(status);
        return ResponseEntity.ok(registrations);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ProviderRegistration> getRegistrationById(@PathVariable Long id) {
        ProviderRegistration registration = registrationService.getRegistrationById(id);
        return ResponseEntity.ok(registration);
    }
    @PutMapping("/{id}/approve")
    public ResponseEntity<?> approveRegistration(@PathVariable Long id) {
        Optional<ProviderRegistration> optional = registrationRepository.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Provider not found");
        }

        ProviderRegistration registration = optional.get();
        registration.setStatus(ProviderRegistration.RegistrationStatus.APPROVED);
        registration.setReviewedDate(LocalDateTime.now());
        registrationRepository.save(registration);

        emailService.sendApprovalEmail(registration.getEmail(), null);
        return ResponseEntity.ok("Provider approved and email sent");
    }
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectRegistration(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        Optional<ProviderRegistration> optional = registrationRepository.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Provider not found");
        }

        ProviderRegistration registration = optional.get();
        registration.setStatus(ProviderRegistration.RegistrationStatus.REJECTED);
        registration.setReviewedDate(LocalDateTime.now());
        registration.setRejectionReason(payload.getOrDefault("reason", "Not specified"));
        registrationRepository.save(registration);

        emailService.sendRejectionEmail(registration.getEmail());
        return ResponseEntity.ok("Provider rejected and email sent");
    }
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getRegistrationStats() {
        Map<String, Long> stats = registrationService.getRegistrationStats();
        return ResponseEntity.ok(stats);
    }

}
