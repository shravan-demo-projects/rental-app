package com.rental.service;
import com.rental.dto.ReserveEquipmentDTO;
import com.rental.entity.EquipmentReservation;
import com.rental.entity.EquipmentReservation.ReservationStatus;
import com.rental.repository.EquipmentReservationRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class EquipmentReservationService {
    
	@Autowired
    private EquipmentReservationRepository reservationRepository;
    // private final EmailService emailService;
    
    @Transactional
    public EquipmentReservation createReservation(ReserveEquipmentDTO request) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        LocalDate startDate = LocalDate.parse(request.getStartDate(), formatter);
        LocalDate returnDate = LocalDate.parse(request.getReturnDate(), formatter);
        EquipmentReservation reservation = new EquipmentReservation();
        reservation.setName(request.getFullName());
        reservation.setEmail(request.getEmail());
        reservation.setPhone(request.getPhone());
        reservation.setEquipmentType(request.getEquipmentType());
        reservation.setRentalDuration(request.getRentalDuration());
        reservation.setStartDate(startDate);
        reservation.setReturnDate(returnDate);
        reservation.setAddress(request.getAddress());
        reservation.setCity(request.getCity());
        reservation.setState(request.getState());
        reservation.setZipCode(request.getZipCode());
        reservation.setSpecialRequirements(request.getSpecialRequirements());
        reservation.setStatus(ReservationStatus.PENDING);
        
        EquipmentReservation saved = reservationRepository.save(reservation);
        
        // Send confirmation email to customer
        // emailService.sendReservationConfirmation(saved);
        
        // Notify admin about new reservation
        // emailService.notifyAdminNewReservation(saved);
        
        return saved;
    }
    
    public List<EquipmentReservation> getAllReservations() {
        return reservationRepository.findAllByOrderByCreatedAtDesc();
    }
    
    public List<EquipmentReservation> getReservationsByStatus(ReservationStatus status) {
        return reservationRepository.findByStatus(status);
    }
    
    public EquipmentReservation getReservationById(Long id) {
        return reservationRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Reservation not found"));
    }
    
    public List<EquipmentReservation> getReservationsByEmail(String email) {
        return reservationRepository.findByEmail(email);
    }
    
    public List<EquipmentReservation> getReservationsByProvider(Long providerId) {
        return reservationRepository.findByAssignedProviderId(providerId);
    }
    
    public List<EquipmentReservation> getReservationsByDateRange(LocalDate startDate, LocalDate endDate) {
        return reservationRepository.findByStartDateBetween(startDate, endDate);
    }
    
    public List<EquipmentReservation> getReservationsByEquipmentType(String equipmentType) {
        return reservationRepository.findByEquipmentType(equipmentType);
    }
    
    @Transactional
    public EquipmentReservation confirmReservation(Long id) {
        EquipmentReservation reservation = getReservationById(id);
        
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new RuntimeException("Reservation is not in pending status");
        }
        
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setConfirmedAt(LocalDateTime.now());
        
        EquipmentReservation updated = reservationRepository.save(reservation);
        
        // Send confirmation email to customer
        // emailService.sendReservationConfirmedEmail(updated);
        
        return updated;
    }
    
    @Transactional
    public EquipmentReservation assignToProvider(Long id, Long providerId) {
        EquipmentReservation reservation = getReservationById(id);
        
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new RuntimeException("Reservation must be confirmed before assignment");
        }
        
        reservation.setStatus(ReservationStatus.ASSIGNED);
        reservation.setAssignedProviderId(providerId);
        
        EquipmentReservation updated = reservationRepository.save(reservation);
        
        // Notify provider about assignment
        // emailService.notifyProviderAssignment(updated, providerId);
        
        // Notify customer about assignment
        // emailService.notifyCustomerAssignment(updated);
        
        return updated;
    }
    
    @Transactional
    public EquipmentReservation updateReservationStatus(Long id, ReservationStatus newStatus) {
        EquipmentReservation reservation = getReservationById(id);
        
        reservation.setStatus(newStatus);
        
        EquipmentReservation updated = reservationRepository.save(reservation);
        
        // Send status update email to customer
        // emailService.sendStatusUpdateEmail(updated);
        
        return updated;
    }
    
    @Transactional
    public EquipmentReservation cancelReservation(Long id, String reason) {
        EquipmentReservation reservation = getReservationById(id);
        
        if (reservation.getStatus() == ReservationStatus.COMPLETED || 
            reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new RuntimeException("Cannot cancel this reservation");
        }
        
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancellationReason(reason);
        
        EquipmentReservation updated = reservationRepository.save(reservation);
        
        // Send cancellation email to customer
        // emailService.sendCancellationEmail(updated);
        
        return updated;
    }
    
    public Map<String, Long> getReservationStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", reservationRepository.count());
        stats.put("pending", reservationRepository.countByStatus(ReservationStatus.PENDING));
        stats.put("confirmed", reservationRepository.countByStatus(ReservationStatus.CONFIRMED));
        stats.put("assigned", reservationRepository.countByStatus(ReservationStatus.ASSIGNED));
        stats.put("inTransit", reservationRepository.countByStatus(ReservationStatus.IN_TRANSIT));
        stats.put("delivered", reservationRepository.countByStatus(ReservationStatus.DELIVERED));
        stats.put("completed", reservationRepository.countByStatus(ReservationStatus.COMPLETED));
        stats.put("cancelled", reservationRepository.countByStatus(ReservationStatus.CANCELLED));
        return stats;
    }
}