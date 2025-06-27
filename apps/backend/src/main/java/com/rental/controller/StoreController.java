package com.rental.controller;

import com.rental.dto.StoreLocationDTO;
import com.rental.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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
    public ResponseEntity<String> addStore(@Valid @RequestBody StoreLocationDTO dto,
                                           @RequestParam(defaultValue = "20") int radius) {
        return storeService.addStoreWithZipCodes(dto, radius);
    }


    @GetMapping("/getallstores")
    public ResponseEntity<List<StoreLocationDTO>> getAllStores() {
        return storeService.getAllStores();
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreLocationDTO> getStoreById(@PathVariable Long id) {
        return storeService.getStoreById(id);
    }

//    @PutMapping("/{id}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> updateStore(@PathVariable Long id, @Valid @RequestBody StoreLocationDTO dto) {
//        return storeService.updateStore(id, dto);
//    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateStore(@PathVariable Long id,
                                              @Valid @RequestBody StoreLocationDTO dto,
                                              @RequestParam(required = false) Integer radius) {
        return storeService.updateStore(id, dto, radius);
    }


    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteStore(@PathVariable Long id) {
        return storeService.deleteStore(id);
    }
}
