package com.rental.controller;

import com.rental.dto.DeliverabilityResponse;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.StoreLocationDTO;
import com.rental.dto.SuccessResponse;
import com.rental.service.StoreService;
import org.springframework.data.domain.Page;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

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

    @GetMapping("/getallstorespaged")
    public ResponseEntity<SuccessResponse> getAllStoresPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam Map<String, String> allParams) {

        Map<String, String> filters = new HashMap<> (allParams);
        filters.remove("page");
        filters.remove("size");
        filters.remove("sortBy");
        filters.remove("sortDir");

        Page<StoreLocationDTO> stores = storeService.getAllStoresPaged(page, size, sortBy, sortDir, filters);
        return ResponseBuilder.build(HttpStatus.OK, "All stores fetched successfully with pagination.", stores);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getStoreById(@PathVariable Long id) {
        StoreLocationDTO store = storeService.getStoreById(id);
        return ResponseBuilder.build(HttpStatus.OK, "Store fetched successfully.", store);
    }

    @GetMapping("/by-name")
    public ResponseEntity<SuccessResponse> getStoresByName(@RequestParam String name) {
        List<StoreLocationDTO> stores = storeService.getStoresByName(name);
        if (stores.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No stores found with that name.", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Stores fetched successfully by name.", stores);
    }
    
    @GetMapping("/by-address")
    public ResponseEntity<SuccessResponse> getStoresByAddress(@RequestParam String address) {
        List<StoreLocationDTO> stores = storeService.getStoresByAddress(address);
        if (stores.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No stores found with that address.", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Stores fetched successfully by address.", stores);
    }

    @GetMapping("/by-city")
    public ResponseEntity<SuccessResponse> getStoresByCity(@RequestParam String city) {
        List<StoreLocationDTO> stores = storeService.getStoresByCity(city);
        if (stores.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No stores found with that city.", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Stores fetched successfully by city.", stores);
    }

    @GetMapping("/by-state")
    public ResponseEntity<SuccessResponse> getStoresByState(@RequestParam String state) {
        List<StoreLocationDTO> stores = storeService.getStoresByState(state);
        if (stores.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No stores found with that state.", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Stores fetched successfully by state.", stores);
    }

    @GetMapping("/by-radius")
    public ResponseEntity<SuccessResponse> getStoresByRadius(@RequestParam String radius) {
        List<StoreLocationDTO> stores = storeService.getStoresByRadius(radius);
        if (stores.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No stores found within that radius.", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Stores fetched successfully by radius.", stores);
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
