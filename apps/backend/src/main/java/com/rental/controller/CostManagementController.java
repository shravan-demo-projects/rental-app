//package com.rental.controller;
//
//import com.rental.dto.CostManagementDTO;
//import com.rental.service.CostManagementService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//
//@RestController
//@RequestMapping("/costmangement")
//@PreAuthorize("hasAuthority('ADMIN')")
//public class CostManagementController {
//
//    @Autowired
//    private CostManagementService costService;
//
//    @PostMapping("/createsecuritydeposit")
//    public ResponseEntity<CostManagementDTO> create(@Valid @RequestBody CostManagementDTO dto) {
//        return ResponseEntity.ok(costService.createCost(dto));
//    }
//
//    @GetMapping("/getall")
//    public ResponseEntity<List<CostManagementDTO>> getAll() {
//        return ResponseEntity.ok(costService.getAllCosts());
//    }
//
//    @PutMapping("/updatesecuritydeposit/{id}")
//    public ResponseEntity<CostManagementDTO> update(@PathVariable Long id, @Valid @RequestBody CostManagementDTO dto) {
//        return ResponseEntity.ok(costService.updateCost(id, dto));
//    }
//
//    @DeleteMapping("/deletesecuritydeposit/{id}")
//    public ResponseEntity<Void> delete(@PathVariable Long id) {
//        costService.deleteCost(id);
//        return ResponseEntity.noContent().build();
//    }
//}


package com.rental.controller;

import com.rental.dto.CostManagementDTO;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.CostManagementService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/costmangement")
@PreAuthorize("hasAuthority('ADMIN')")
public class CostManagementController {

    @Autowired
    private CostManagementService costService;

    @PostMapping("/createsecuritydeposit")
    public ResponseEntity<SuccessResponse> create(@Valid @RequestBody CostManagementDTO dto) {
        CostManagementDTO result = costService.createCost(dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Cost created successfully", result);
    }

    @GetMapping("/getall")
    public ResponseEntity<SuccessResponse> getAll() {
        List<CostManagementDTO> allCosts = costService.getAllCosts();
        return ResponseBuilder.build(HttpStatus.OK, "All costs fetched successfully", allCosts);
    }

    @PutMapping("/updatesecuritydeposit/{id}")
    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @Valid @RequestBody CostManagementDTO dto) {
        CostManagementDTO updated = costService.updateCost(id, dto);
        return ResponseBuilder.build(HttpStatus.OK, "Cost updated successfully", updated);
    }


  @DeleteMapping("/deletesecuritydeposit/{id}")
  public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
      costService.deleteCost(id);
      String successDataMessage = "Security deposit cost with ID " + id + " deleted successfully.";
      
      return ResponseBuilder.build(HttpStatus.OK, "Cost deleted successfully", successDataMessage);
  }
  
  @GetMapping("/categories")
  public ResponseEntity<SuccessResponse> getAllProductCategories() {
      Set<String> categories = costService.getAllProductCategories();
      return ResponseBuilder.build(HttpStatus.OK, "Product categories fetched successfully", categories);
  }
  
}


