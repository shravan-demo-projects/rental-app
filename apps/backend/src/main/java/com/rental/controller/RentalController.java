package com.rental.controller;

import com.rental.dto.RentalOrderRequest;

import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/rental")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @PostMapping("/place")
    public ResponseEntity<String> placeOrder(@RequestBody RentalOrderRequest request) {
        return rentalService.placeRentalOrder(request);
    }
}
