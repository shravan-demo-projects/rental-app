//package com.rental.controller;
//
//import com.rental.dto.StoreLocationDTO;
//import com.rental.service.StoreService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//import java.util.List;
//
//@RestController
//@RequestMapping("/stores")
//public class StoreController {
//
//    @Autowired
//    private StoreService storeService;
//    
//    @PostMapping("/addstore")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> addStore(@Valid @RequestBody StoreLocationDTO dto,
//                                           @RequestParam(defaultValue = "20") int radius) {
//        return storeService.addStoreWithZipCodes(dto, radius);
//    }
//
//
//    @GetMapping("/getallstores")
//    public ResponseEntity<List<StoreLocationDTO>> getAllStores() {
//        return storeService.getAllStores();
//    }
//
//    @GetMapping("/{id}")
//    public ResponseEntity<StoreLocationDTO> getStoreById(@PathVariable Long id) {
//        return storeService.getStoreById(id);
//    }
//    
//    @PutMapping("/{id}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> updateStore(@PathVariable Long id,
//                                              @Valid @RequestBody StoreLocationDTO dto,
//                                              @RequestParam(required = false) Integer radius) {
//        return storeService.updateStore(id, dto, radius);
//    }
//
//
//    @DeleteMapping("/{id}")
//    @PreAuthorize("hasAuthority('ADMIN')")
//    public ResponseEntity<String> deleteStore(@PathVariable Long id) {
//        return storeService.deleteStore(id);
//    }
//}

package com.rental.controller;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.StoreLocationDTO;
import com.rental.dto.SuccessResponse;
import com.rental.service.StoreService;
import jakarta.servlet.http.HttpServletRequest;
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
                                                    @RequestParam(defaultValue = "20") int radius,
                                                    HttpServletRequest httpRequest) {
        Long storeId = storeService.addStoreWithZipCodes(dto, radius);
        return ResponseBuilder.build(HttpStatus.CREATED, "Store with auto-fetched zip codes and business hours added successfully.", storeId, httpRequest);
    }

    @GetMapping("/getallstores")
    public ResponseEntity<SuccessResponse> getAllStores(HttpServletRequest httpRequest) {
        List<StoreLocationDTO> stores = storeService.getAllStores();
        return ResponseBuilder.build(HttpStatus.OK, "All stores fetched successfully.", stores, httpRequest);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getStoreById(@PathVariable Long id, HttpServletRequest httpRequest) {
        StoreLocationDTO store = storeService.getStoreById(id);
        // The service layer will throw an exception if not found, which a global handler would catch
        // If no global handler, this would imply storeService.getStoreById returns null for not found,
        // which isn't ideal. Assuming it throws an exception now.
        return ResponseBuilder.build(HttpStatus.OK, "Store fetched successfully.", store, httpRequest);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updateStore(@PathVariable Long id,
                                                       @Valid @RequestBody StoreLocationDTO dto,
                                                       @RequestParam(required = false) Integer radius,
                                                       HttpServletRequest httpRequest) {
        storeService.updateStore(id, dto, radius);
        return ResponseBuilder.build(HttpStatus.OK, "Store updated successfully.", null, httpRequest);
    }


    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteStore(@PathVariable Long id, HttpServletRequest httpRequest) {
        storeService.deleteStore(id);
        return ResponseBuilder.build(HttpStatus.OK, "Store deleted successfully.", null, httpRequest);
    }
}
