package com.rental.controller;

import com.rental.dto.DeliveryAddressDTO;
import com.rental.service.DeliveryAddressService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/addresses")
public class DeliveryAddressController {

    @Autowired
    private DeliveryAddressService deliveryAddressService;

    @PostMapping("/user/add")
    public ResponseEntity<String> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForUser(dto);
    }

    @GetMapping("/user/list")
    public ResponseEntity<?> getUserAddresses(@RequestParam Long userId) {
        return deliveryAddressService.getAddressesByUser(userId);
    }

    @PostMapping("/guest/add")
    public ResponseEntity<String> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForGuest(dto);
    }

    @GetMapping("/guest/list")
    public ResponseEntity<?> getAddressForGuest(@RequestParam String sessionId) {
        return deliveryAddressService.getAddressBySessionId(sessionId);
    }

    @PutMapping("/update/{addressId}")
    public ResponseEntity<String> updateAddress(@PathVariable Long addressId, @Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.updateDeliveryAddress(addressId, dto);
    }

    @DeleteMapping("/delete/{addressId}")
    public ResponseEntity<String> deleteAddress(@PathVariable Long addressId) {
        return deliveryAddressService.deleteDeliveryAddress(addressId);
    }
}
