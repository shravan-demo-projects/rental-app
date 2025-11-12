package com.rental.controller;
import com.rental.dto.ResponseBuilder;
// import com.rental.dto.ReservationStatusUpdateRequest;
import com.rental.entity.EquipmentReservation;
import com.rental.entity.EquipmentReservation.ReservationStatus;
import com.rental.service.EquipmentReservationService;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/reservations")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminReservationController {
    
	@Autowired
    private EquipmentReservationService reservationService;
    
    @GetMapping
    public ResponseEntity<ResponseBuilder> getAllReservations() {
        List<EquipmentReservation> reservations = reservationService.getAllReservations();
        return ResponseEntity.ok(new ResponseBuilder(true, "Reservations retrieved successfully", reservations));
    }
    
    @GetMapping("/status/{status}")
    public ResponseEntity<ResponseBuilder> getReservationsByStatus(@PathVariable String status) {
        try {
            ReservationStatus reservationStatus = ReservationStatus.valueOf(status.toUpperCase());
            List<EquipmentReservation> reservations = 
                reservationService.getReservationsByStatus(reservationStatus);
            return ResponseEntity.ok(new ResponseBuilder(true, "Reservations retrieved successfully", reservations));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ResponseBuilder(false, "Invalid status value", null));
        }
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ResponseBuilder> getReservationById(@PathVariable Long id) {
        try {
            EquipmentReservation reservation = reservationService.getReservationById(id);
            return ResponseEntity.ok(new ResponseBuilder(true, "Reservation retrieved successfully", reservation));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/equipment-type/{type}")
    public ResponseEntity<ResponseBuilder> getReservationsByEquipmentType(@PathVariable String type) {
        List<EquipmentReservation> reservations = reservationService.getReservationsByEquipmentType(type);
        return ResponseEntity.ok(new ResponseBuilder(true, "Reservations retrieved successfully", reservations));
    }
    
    @GetMapping("/date-range")
    public ResponseEntity<ResponseBuilder> getReservationsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<EquipmentReservation> reservations = 
            reservationService.getReservationsByDateRange(startDate, endDate);
        return ResponseEntity.ok(new ResponseBuilder(true, "Reservations retrieved successfully", reservations));
    }
    
    @PutMapping("/{id}/confirm")
    public ResponseEntity<ResponseBuilder> confirmReservation(@PathVariable Long id) {
        try {
            EquipmentReservation reservation = reservationService.confirmReservation(id);
            return ResponseEntity.ok(new ResponseBuilder(true, 
                "Reservation confirmed successfully. Customer notified via email.", 
                reservation));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                .body(new ResponseBuilder(false, e.getMessage(), null));
        }
    }
    
    // @PutMapping("/{id}/assign")
    // public ResponseEntity<ResponseBuilder> assignToProvider(
    //         @PathVariable Long id,
    //         @RequestBody ReservationStatusUpdateRequest request) {
    //     try {
    //         if (request.getAssignedProviderId() == null) {
    //             return ResponseEntity.badRequest()
    //                 .body(new ResponseBuilder(false, "Provider ID is required", null));
    //         }
    //         EquipmentReservation reservation = 
    //             reservationService.assignToProvider(id, request.getAssignedProviderId());
    //         return ResponseEntity.ok(new ResponseBuilder(true, 
    //             "Reservation assigned to provider. Both parties notified via email.", 
    //             reservation));
    //     } catch (RuntimeException e) {
    //         return ResponseEntity.badRequest()
    //             .body(new ResponseBuilder(false, e.getMessage(), null));
    //     }
    // }
    
    // @PutMapping("/{id}/status")
    // public ResponseEntity<ResponseBuilder> updateReservationStatus(
    //         @PathVariable Long id,
    //         @RequestBody ReservationStatusUpdateRequest request) {
    //         try {
    //         ReservationStatus newStatus = ReservationStatus.valueOf(request.getStatus().toUpperCase());
    //         EquipmentReservation reservation = 
    //             reservationService.updateReservationStatus(id, newStatus);
    //         return ResponseEntity.ok(new ResponseBuilder(true, 
    //             "Reservation status updated successfully. Customer notified via email.", 
    //             reservation));
    //     } catch (IllegalArgumentException e) {
    //         return ResponseEntity.badRequest()
    //             .body(new ResponseBuilder(false, "Invalid status value", null));
    //     } catch (RuntimeException e) {
    //         return ResponseEntity.badRequest()
    //             .body(new ResponseBuilder(false, e.getMessage(), null));
    //     }
    // }
    
    // @DeleteMapping("/{id}/cancel")
    // public ResponseEntity<ResponseBuilder> cancelReservation(
    //         @PathVariable Long id,
    //         @RequestBody ReservationStatusUpdateRequest request) {
    //     try {
    //         EquipmentReservation reservation = 
    //             reservationService.cancelReservation(id, request.getCancellationReason());
    //         return ResponseEntity.ok(new ResponseBuilder(true, 
    //             "Reservation cancelled successfully. Customer notified via email.", 
    //             reservation));
    //     } catch (RuntimeException e) {
    //         return ResponseEntity.badRequest()
    //             .body(new ResponseBuilder(false, e.getMessage(), null));
    //     }
    // }
    
    @GetMapping("/stats")
    public ResponseEntity<ResponseBuilder> getReservationStats() {
        Map<String, Long> stats = reservationService.getReservationStats();
        return ResponseEntity.ok(new ResponseBuilder(true, "Statistics retrieved successfully", stats));
    }
}
