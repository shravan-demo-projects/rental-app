package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rental.dto.DeliveryDTO;
import com.rental.service.DeliveryService;

@RestController
@RequestMapping("/deliveries")
public class DeliveryController {

    @Autowired
    DeliveryService deliveryService;

    @PostMapping("/")
    public ResponseEntity<String> createDelivery(@RequestBody DeliveryDTO dto) {
        deliveryService.createDelivery(dto);
        return ResponseEntity.ok("Delivery created successfully");
    }
}
