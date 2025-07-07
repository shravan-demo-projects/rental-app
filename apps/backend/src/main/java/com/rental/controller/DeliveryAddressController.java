//package com.rental.controller;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.dto.MergeAddressRequest;
//import com.rental.service.DeliveryAddressService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/delivery-addresses")
//public class DeliveryAddressController {
//
//    @Autowired
//    private DeliveryAddressService deliveryAddressService;
//
//    @PostMapping("/user")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<String> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.addDeliveryAddressForUser(dto);
//    }
//
//    @GetMapping("/user/{userId}")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<?> getAddressesByUser(@PathVariable Long userId) {
//        return deliveryAddressService.getAddressesByUser(userId);
//    }
//    
//    @PostMapping("/guest")
//    public ResponseEntity<String> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.addDeliveryAddressForGuest(dto);
//    }
//
//    @GetMapping("/guest")
//    public ResponseEntity<?> getAddressesBySessionId(@RequestParam String sessionId) {
//        return deliveryAddressService.getAddressBySessionId(sessionId);
//    }
//    
//    @PutMapping("/guest/{addressId}")
//    public ResponseEntity<String> updateGuestAddress(@PathVariable Long addressId,
//                                                     @RequestParam String sessionId,
//                                                     @Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.updateGuestDeliveryAddress(addressId, sessionId, dto);
//    }
//
//    @DeleteMapping("/guest/{addressId}")
//    public ResponseEntity<String> deleteGuestAddress(@PathVariable Long addressId,
//                                                     @RequestParam String sessionId) {
//        return deliveryAddressService.deleteGuestDeliveryAddress(addressId, sessionId);
//    }
//
//    
//    @PostMapping("/merge")
//    @PreAuthorize("hasAuthority('USER')")
//    public ResponseEntity<String> mergeAddresses(@RequestBody MergeAddressRequest request) {
//        return deliveryAddressService.mergeAddresses(request);
//    }
//
//
//    @PutMapping("/{addressId}")
//    public ResponseEntity<String> updateAddress(@PathVariable Long addressId, @Valid @RequestBody DeliveryAddressDTO dto) {
//        return deliveryAddressService.updateDeliveryAddress(addressId, dto);
//    }
//
//    @DeleteMapping("/{addressId}")
//    public ResponseEntity<String> deleteAddress(@PathVariable Long addressId) {
//        return deliveryAddressService.deleteDeliveryAddress(addressId);
//    }
//}

package com.rental.controller;

import com.rental.dto.*;
import com.rental.service.DeliveryAddressService;
import jakarta.servlet.http.HttpServletRequest;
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

    /* ---------- USER ---------- */

    @PostMapping("/user")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> addAddressForUser(@Valid @RequestBody DeliveryAddressDTO dto,
                                                             HttpServletRequest request) {
        return deliveryAddressService.addDeliveryAddressForUser(dto, request);
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> getAddressesByUser(@PathVariable Long userId,
                                                              HttpServletRequest request) {
        return deliveryAddressService.getAddressesByUser(userId, request);
    }

    /* ---------- GUEST ---------- */

    @PostMapping("/guest")
    public ResponseEntity<SuccessResponse> addAddressForGuest(@Valid @RequestBody DeliveryAddressDTO dto,
                                                              HttpServletRequest request) {
        return deliveryAddressService.addDeliveryAddressForGuest(dto, request);
    }

    @GetMapping("/guest")
    public ResponseEntity<SuccessResponse> getAddressesBySessionId(@RequestParam String sessionId,
                                                                   HttpServletRequest request) {
        return deliveryAddressService.getAddressBySessionId(sessionId, request);
    }

    @PutMapping("/guest/{addressId}")
    public ResponseEntity<SuccessResponse> updateGuestAddress(@PathVariable Long addressId,
                                                              @RequestParam String sessionId,
                                                              @Valid @RequestBody DeliveryAddressDTO dto,
                                                              HttpServletRequest request) {
        return deliveryAddressService.updateGuestDeliveryAddress(addressId, sessionId, dto, request);
    }

    @DeleteMapping("/guest/{addressId}")
    public ResponseEntity<SuccessResponse> deleteGuestAddress(@PathVariable Long addressId,
                                                              @RequestParam String sessionId,
                                                              HttpServletRequest request) {
        return deliveryAddressService.deleteGuestDeliveryAddress(addressId, sessionId, request);
    }

    /* ---------- MERGE / CRUD ---------- */

    @PostMapping("/merge")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> mergeAddresses(@RequestBody MergeAddressRequest mergeRequest,
                                                          HttpServletRequest request) {
        return deliveryAddressService.mergeAddresses(mergeRequest, request);
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<SuccessResponse> updateAddress(@PathVariable Long addressId,
                                                         @Valid @RequestBody DeliveryAddressDTO dto,
                                                         HttpServletRequest request) {
        return deliveryAddressService.updateDeliveryAddress(addressId, dto, request);
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<SuccessResponse> deleteAddress(@PathVariable Long addressId,
                                                         HttpServletRequest request) {
        return deliveryAddressService.deleteDeliveryAddress(addressId, request);
    }
}

