package com.rental.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_reservations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentReservation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false)
    private String email;
    
    @Column(nullable = false)
    private String phone;
    
    @Column(nullable = false)
    private String equipmentType;
    
    @Column(nullable = false)
    private String rentalDuration;
    
    @Column(name="start_date",nullable = false)
    private LocalDate startDate;
    @Column(name= "return_date",nullable = false)
    private LocalDate returnDate;
    
    @Column(nullable = false)
    private String address;
    
    @Column(nullable = false)
    private String city;
    
    @Column(nullable = false)
    private String state;
    
    @Column(nullable = false)
    private String zipCode;
    
    @Column(columnDefinition = "TEXT")
    private String specialRequirements;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.PENDING;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    private LocalDateTime confirmedAt;
    
    private Long assignedProviderId;
    
    private String cancellationReason;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public enum ReservationStatus {
        PENDING, CONFIRMED, ASSIGNED, IN_TRANSIT, DELIVERED, COMPLETED, CANCELLED
    }
}