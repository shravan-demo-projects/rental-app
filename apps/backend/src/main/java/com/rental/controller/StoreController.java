package com.rental.controller;

import com.rental.dto.DeliverabilityResponse;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.StoreLocationDTO;
import com.rental.dto.SuccessResponse;
import com.rental.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/stores")
public class StoreController {

    @Autowired
    private StoreService storeService;

    @PostMapping("/addstore")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> addStore(@Valid @RequestBody StoreLocationDTO dto,
                                                    @RequestParam(defaultValue = "20") int radius) {
        Long storeId = storeService.addStoreWithZipCodes(dto, radius);
        return ResponseBuilder.build(HttpStatus.CREATED, "Store with auto-fetched zip codes and business hours added successfully.", storeId);
    }

    @GetMapping("/getallstores")
    public ResponseEntity<SuccessResponse> getAllStores() {
        List<StoreLocationDTO> stores = storeService.getAllStores();
        return ResponseBuilder.build(HttpStatus.OK, "All stores fetched successfully.", stores);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getStoreById(@PathVariable Long id) {
        StoreLocationDTO store = storeService.getStoreById(id);
        return ResponseBuilder.build(HttpStatus.OK, "Store fetched successfully.", store);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<?> updateStore(@PathVariable Long id,
                                                       @Valid @RequestBody StoreLocationDTO dto,
                                                       @RequestParam(required = false) Integer radius) {
       Long storeId = storeService.updateStore(id, dto, radius);
        return ResponseBuilder.build(HttpStatus.OK, "Store updated successfully.", storeId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteStore(@PathVariable Long id) {
        storeService.deleteStore(id);
        return ResponseBuilder.build(HttpStatus.OK, "Store deleted successfully.", null);
    }
    
    @GetMapping("/deliverability")
    public ResponseEntity<SuccessResponse> checkDeliverability(
            @RequestParam String zip,
            @RequestParam Double lat,
            @RequestParam Double lon
    ) {
    	
        if (zip == null || zip.isBlank() || lat == null || lon == null ||
            lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid zip/lat/lon", null);
        }
    	
        DeliverabilityResponse resp = storeService.checkDeliverability(zip, lat, lon);
        String message = resp.isDeliverable() ? "Deliverable" : "Not deliverable";
        return ResponseBuilder.build(HttpStatus.OK, message, resp);
    }

}
