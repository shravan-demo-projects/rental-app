package com.rental.repository;
import com.rental.entity.EquipmentReservation;
import com.rental.entity.EquipmentReservation.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
// import java.util.Optional;

@Repository
public interface EquipmentReservationRepository extends JpaRepository<EquipmentReservation, Long> {
    
    List<EquipmentReservation> findByStatus(ReservationStatus status);
    
    List<EquipmentReservation> findAllByOrderByCreatedAtDesc();
    
    List<EquipmentReservation> findByEmail(String email);
    
    List<EquipmentReservation> findByAssignedProviderId(Long providerId);
    
    List<EquipmentReservation> findByStartDateBetween(LocalDate startDate, LocalDate endDate);
    
    List<EquipmentReservation> findByEquipmentType(String equipmentType);
    
    long countByStatus(ReservationStatus status);
}