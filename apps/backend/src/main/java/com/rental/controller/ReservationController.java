package com.rental.controller;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.ReserveEquipmentDTO;
import com.rental.entity.EquipmentReservation;
import com.rental.service.EquipmentReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {
    
	@Autowired
    private EquipmentReservationService reservationService;
    
    @PostMapping
    public ResponseEntity<ResponseBuilder> createReservation(
            @Valid @RequestBody ReserveEquipmentDTO request) {
        try {
            EquipmentReservation reservation = reservationService.createReservation(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResponseBuilder (true, 
                    "Reservation created successfully! We will contact you shortly.", 
                    reservation));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ResponseBuilder (false, e.getMessage(), null));
        }
    }
    
    @GetMapping("/track/{id}")
    public ResponseEntity<ResponseBuilder> trackReservation(@PathVariable Long id) {
        try {
            EquipmentReservation reservation = reservationService.getReservationById(id);
            return ResponseEntity.ok(new ResponseBuilder(true, "Reservation retrieved successfully", reservation));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ResponseBuilder(false, "Reservation not found", null));
        }
    }
    
    @GetMapping("/email/{email}")
    public ResponseEntity<ResponseBuilder> getReservationsByEmail(@PathVariable String email) {
        List<EquipmentReservation> reservations = reservationService.getReservationsByEmail(email);
        return ResponseEntity.ok(new ResponseBuilder(true, "Reservations retrieved successfully", reservations));
    }
    
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ResponseBuilder> cancelReservation(
            @PathVariable Long id,
            @RequestBody(required = false) String reason) {
        try {
            EquipmentReservation reservation = reservationService.cancelReservation(id, reason);
            return ResponseEntity.ok(new ResponseBuilder(true, "Reservation cancelled successfully", reservation));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ResponseBuilder(false, e.getMessage(), null));
        }
    }
}