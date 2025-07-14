//package com.rental.controller;
//
//import com.rental.dto.DeliveryDistanceRateDTO;
//import com.rental.service.DeliveryDistanceRateService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//
//@RestController
//@RequestMapping("/delivery-rates")
//@PreAuthorize("hasAuthority('ADMIN')")
//public class DeliveryDistanceRateController {
//
//	@Autowired
//    private DeliveryDistanceRateService service;
//
//    @PostMapping("/createdeliverycharge")
//    public ResponseEntity<DeliveryDistanceRateDTO> create(@RequestBody DeliveryDistanceRateDTO dto) {
//        return ResponseEntity.ok(service.createDeliveryRate(dto));
//    }
//
//    @PutMapping("/updatedeliverycharge/{id}")
//    public ResponseEntity<DeliveryDistanceRateDTO> update(@PathVariable Long id, @RequestBody DeliveryDistanceRateDTO dto) {
//        return ResponseEntity.ok(service.updateDeliveryRate(id, dto));
//    }
//
//    @DeleteMapping("/deletedeliverycharge/{id}")
//    public ResponseEntity<Void> delete(@PathVariable Long id) {
//        service.deleteDeliveryRate(id);
//        return ResponseEntity.noContent().build();
//    }
//
//    @GetMapping("/getall")
//    public ResponseEntity<List<DeliveryDistanceRateDTO>> getAll() {
//        return ResponseEntity.ok(service.getAllDeliveryRates());
//    }
//
//    @GetMapping("/{id}")
//    public ResponseEntity<DeliveryDistanceRateDTO> getById(@PathVariable Long id) {
//        return ResponseEntity.ok(service.getDeliveryRateById(id));
//    }
//}

package com.rental.controller;

import com.rental.dto.DeliveryDistanceRateDTO;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.DeliveryDistanceRateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/delivery-rates")
@PreAuthorize("hasAuthority('ADMIN')")
public class DeliveryDistanceRateController {

    @Autowired
    private DeliveryDistanceRateService service;

    @PostMapping("/createdeliverycharge")
    public ResponseEntity<SuccessResponse> create(@RequestBody DeliveryDistanceRateDTO dto) {
        DeliveryDistanceRateDTO saved = service.createDeliveryRate(dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Delivery charge created successfully", saved);
    }

    @PutMapping("/updatedeliverycharge/{id}")
    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @RequestBody DeliveryDistanceRateDTO dto) {
        DeliveryDistanceRateDTO updated = service.updateDeliveryRate(id, dto);
        return ResponseBuilder.build(HttpStatus.OK, "Delivery charge updated successfully", updated);
    }

    @DeleteMapping("/deletedeliverycharge/{id}")
    public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
        service.deleteDeliveryRate(id);
     String successDataMessage = "Delivery charge with ID " + id + " deleted successfully.";
        
        return ResponseBuilder.build(HttpStatus.OK, "Cost deleted successfully", successDataMessage);
        
    }

    @GetMapping("/getall")
    public ResponseEntity<SuccessResponse> getAll() {
        List<DeliveryDistanceRateDTO> list = service.getAllDeliveryRates();
        return ResponseBuilder.build(HttpStatus.OK, "All delivery charges fetched successfully", list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getById(@PathVariable Long id) {
        DeliveryDistanceRateDTO dto = service.getDeliveryRateById(id);
        return ResponseBuilder.build(HttpStatus.OK, "Delivery charge fetched successfully", dto);
    }
}

