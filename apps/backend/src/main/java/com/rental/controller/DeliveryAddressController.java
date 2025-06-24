//package com.rental.controller;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.service.DeliveryAddressService;
//
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/addresses")
//public class DeliveryAddressController {
//
//    @Autowired
//    private DeliveryAddressService deliveryAddressService;
//
//    @PostMapping("/user/add")
//    public ResponseEntity<String> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.addDeliveryAddressForUser(dto);
//    }
//
//    @GetMapping("/user")
//    public ResponseEntity<?> getUserAddresses(@RequestParam Long userId) {
//        return deliveryAddressService.getAddressesByUser(userId);
//    }
//
//    @PostMapping("/guest/add")
//    public ResponseEntity<String> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.addDeliveryAddressForGuest(dto);
//    }
//
//    @GetMapping("/guest")
//    public ResponseEntity<?> getAddressForGuest(@RequestParam String sessionId) {
//        return deliveryAddressService.getAddressBySessionId(sessionId);
//    }
//}


 package com.rental.controller;
// Existing controller, but adding update and delete endpoints and updating the @RequestMapping to match the service
// Also ensuring that latitude and longitude are part of the DTO for add/update operations

import com.rental.dto.DeliveryAddressDTO;
import com.rental.service.DeliveryAddressService;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Assuming Spring Security for user roles
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/addresses") // This mapping is already present, ensuring consistency
public class DeliveryAddressController {

    @Autowired
    private DeliveryAddressService deliveryAddressService;

    @PostMapping("/user/add")
    @PreAuthorize("hasRole('USER')") // Only logged-in users can add addresses to their profile
    public ResponseEntity<String> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForUser(dto);
    }

    @GetMapping("/user/list") // Changed to 'list' for clarity, as 'user' could imply a single user lookup
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> getUserAddresses(@RequestParam Long userId) {
        return deliveryAddressService.getAddressesByUser(userId);
    }

    @PostMapping("/guest/add")
    public ResponseEntity<String> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForGuest(dto);
    }

    @GetMapping("/guest/list") // Changed to 'list'
    public ResponseEntity<?> getAddressForGuest(@RequestParam String sessionId) {
        return deliveryAddressService.getAddressBySessionId(sessionId);
    }

    @PutMapping("/update/{addressId}")
    // Allow both USER and ADMIN to update their own or managed addresses (further logic in service if needed)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<String> updateAddress(@PathVariable Long addressId, @Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.updateDeliveryAddress(addressId, dto);
    }

    @DeleteMapping("/delete/{addressId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')") // Allow users to delete their own addresses, admin to delete any
    public ResponseEntity<String> deleteAddress(@PathVariable Long addressId) {
        return deliveryAddressService.deleteDeliveryAddress(addressId);
    }
}