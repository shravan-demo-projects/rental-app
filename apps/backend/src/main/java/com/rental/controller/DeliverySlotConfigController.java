package com.rental.controller;

import com.rental.dto.DeliverySlotConfigDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.DeliverySlotConfigService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/slot-config")
@PreAuthorize("hasAuthority('ADMIN')")
public class DeliverySlotConfigController {

    private static final Logger logger = LoggerFactory.getLogger(DeliverySlotConfigController.class);

    @Autowired
    private DeliverySlotConfigService service;

    @PostMapping("/create-config")
    public ResponseEntity<SuccessResponse> generateSlots(@Valid @RequestBody DeliverySlotConfigDto dto) {
        logger.info("Received request to create a new slot configuration with config: {}", dto);
        DeliverySlotConfigDto savedConfig = service.createAndSaveSlots(dto);
        logger.info("Successfully created slot configuration and regenerated delivery slots. ID: {}", savedConfig.getDeliverySlotId());
        return ResponseBuilder.build(HttpStatus.CREATED, "Delivery slot configuration created successfully", savedConfig);
    }

    @GetMapping("/getallconfigs")
    public ResponseEntity<SuccessResponse> getAllConfigs() {
        logger.info("Received request to get all delivery slot configurations.");
        List<DeliverySlotConfigDto> configs = service.getAllConfigs();
        logger.info("Successfully retrieved {} delivery slot configurations.", configs.size());
        return ResponseBuilder.build(HttpStatus.OK, "All delivery slot configurations retrieved successfully", configs);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getConfigById(@PathVariable Long id) {
        logger.info("Received request to get delivery slot configuration with ID: {}", id);
        DeliverySlotConfigDto config = service.getConfigById(id);
        logger.info("Successfully retrieved delivery slot configuration with ID: {}", id);
        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration retrieved successfully", config);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SuccessResponse> updateConfig(@PathVariable Long id,
                                                        @Valid @RequestBody DeliverySlotConfigDto dto) {
        logger.info("Received request to update delivery slot configuration with ID: {} and new config: {}", id, dto);
        DeliverySlotConfigDto updatedConfig = service.updateConfig(id, dto);
        logger.info("Successfully updated delivery slot configuration with ID: {}", id);
        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration updated successfully", updatedConfig);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessResponse> deleteConfig(@PathVariable Long id) {
        logger.info("Received request to delete delivery slot configuration with ID: {}", id);
        service.deleteConfig(id);
        logger.info("Successfully deleted delivery slot configuration with ID: {}", id);
        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration deleted successfully", id);
    }
    
 // DeliverySlotConfigController.java
    @GetMapping("/current/slots")
    public ResponseEntity<SuccessResponse> getSlotsForCurrentConfig() {
        logger.info("Fetching delivery time slots for current config");
        var slots = service.getSlotsForCurrentConfig();   // returns List<Map<String,String>> or List<DeliveryTimeSlotDTO>
        logger.info("Returning {} slots for current config", slots.size());
        return ResponseBuilder.build(HttpStatus.OK,
                "Unique available delivery time slots retrieved successfully", slots);
    }


}