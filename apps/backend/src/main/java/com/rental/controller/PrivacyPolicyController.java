package com.rental.controller;

import com.rental.dto.PrivacyPolicyDTO;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.PrivacyPolicyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/privacy-policy")
public class PrivacyPolicyController {

    private final PrivacyPolicyService service;

    public PrivacyPolicyController(PrivacyPolicyService service) {
        this.service = service;
    }

    @GetMapping("/get")
    public ResponseEntity<SuccessResponse> getPolicy() {
        PrivacyPolicyDTO dto = service.get();
        if (dto == null) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Privacy policy not found", null);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Privacy policy fetched successfully", dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updatePolicy(@RequestBody PrivacyPolicyDTO dto) {
        PrivacyPolicyDTO updated = service.update(dto.getContent());
        return ResponseBuilder.build(HttpStatus.OK, "Privacy policy updated successfully", updated);
    }
}