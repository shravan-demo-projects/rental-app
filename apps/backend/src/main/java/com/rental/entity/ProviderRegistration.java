package com.rental.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "provider_registrations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProviderRegistration {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String firstName;
    
    @Column(nullable = false)
    private String lastName;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(name="phone" ,nullable = false,unique=true)
    private String phone;
    
    @Column(nullable = false)
    private String businessName;
    
    @Column(nullable = false)
    private String businessType;
    
    @Column(nullable = false)
    private String location;
    
    @Column(nullable = false)
    private Integer experience;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status = RegistrationStatus.PENDING;
    
    private String rejectionReason;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedDate;
    
    private LocalDateTime reviewedDate;

    
    
    @PrePersist
    protected void onCreate() {
        submittedDate = LocalDateTime.now();
    }
    
    public enum RegistrationStatus {
        PENDING, APPROVED, REJECTED
    }
}
