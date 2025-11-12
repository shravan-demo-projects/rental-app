package com.rental.controller;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.ProviderRegDTO;
import com.rental.entity.ProviderRegistration;
import com.rental.service.ProviderRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.rental.dto.SuccessResponse;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/providers")
public class ProviderRegController {
	
	@Autowired
    private ProviderRegistrationService registrationService;
	
	private static final Logger log=LoggerFactory.getLogger(ProviderRegController.class);

    @PostMapping("/registrations")
    public ResponseEntity<SuccessResponse> registerProvider(
            @Valid @RequestBody ProviderRegDTO request) {
    	
        try {
            log.info("Received provider registration request: {}", request);
            
            ProviderRegistration registration = registrationService.submitRegistration(request);
            
            log.info("Successfully registered provider: {}", registration);
            
            return ResponseBuilder.build(
                    HttpStatus.CREATED,
                    "Provider registration submitted successfully",
                    registration
            );
        } catch (Exception e) {
            log.error("Error processing provider registration", e);
            
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error processing registration: " + e.getMessage(),
                    null
            );
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<SuccessResponse> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        log.error("Validation error: {}", errors);
        
        return ResponseBuilder.build(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                errors
        );
    }
}
