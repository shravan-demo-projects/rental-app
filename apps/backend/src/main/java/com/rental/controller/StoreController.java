package com.rental.controller;

import com.rental.dto.StoreLocationDTO;
import com.rental.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/stores")
public class StoreController {

    @Autowired
    private StoreService storeService;

    @PostMapping("/add")
    public ResponseEntity<String> addStore(@Valid @RequestBody StoreLocationDTO dto) {
        return storeService.addStoreWithZipCodes(dto);
    }

    @GetMapping
    public ResponseEntity<List<StoreLocationDTO>> getAllStores() {
        return storeService.getAllStores();
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreLocationDTO> getStoreById(@PathVariable Long id) {
        return storeService.getStoreById(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> updateStore(@PathVariable Long id, @Valid @RequestBody StoreLocationDTO dto) {
        return storeService.updateStore(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteStore(@PathVariable Long id) {
        return storeService.deleteStore(id);
    }
}
