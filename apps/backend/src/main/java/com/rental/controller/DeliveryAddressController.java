package com.rental.controller;

import com.rental.dto.*;
import com.rental.service.DeliveryAddressService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/delivery-addresses")
public class DeliveryAddressController {

    @Autowired
    private DeliveryAddressService deliveryAddressService;

    @PostMapping("/user")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForUser(dto);
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> getAddressesByUser(@PathVariable Long userId) {
        return deliveryAddressService.getAddressesByUser(userId);
    }

    @PostMapping("/guest")
    public ResponseEntity<SuccessResponse> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.addDeliveryAddressForGuest(dto);
    }

    @GetMapping("/guest")
    public ResponseEntity<SuccessResponse> getAddressesBySessionId(@RequestParam String sessionId) {
        return deliveryAddressService.getAddressBySessionId(sessionId);
    }

    @PutMapping("/guest/{addressId}")
    public ResponseEntity<SuccessResponse> updateGuestAddress(@PathVariable Long addressId,
                                                              @RequestParam String sessionId,
                                                              @Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.updateGuestDeliveryAddress(addressId, sessionId, dto);
    }

    @DeleteMapping("/guest/{addressId}")
    public ResponseEntity<SuccessResponse> deleteGuestAddress(@PathVariable Long addressId,
                                                              @RequestParam String sessionId) {
        return deliveryAddressService.deleteGuestDeliveryAddress(addressId, sessionId);
    }
    @PostMapping("/merge")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> mergeAddresses(@RequestBody MergeAddressRequest mergeRequest) {
        return deliveryAddressService.mergeAddresses(mergeRequest);
    }

    @PutMapping("/{addressId}")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> updateAddress(@PathVariable Long addressId,
                                                         @Valid @RequestBody DeliveryAddressDTO dto) {
        return deliveryAddressService.updateDeliveryAddress(addressId, dto);
    }

    @DeleteMapping("/{addressId}")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> deleteAddress(@PathVariable Long addressId) {
        return deliveryAddressService.deleteDeliveryAddress(addressId);
    }
}

