package com.rental.controller;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @PostMapping("/contact-us")
    public ResponseEntity<?> createContactUs(@Valid @RequestBody ContactUsDto contactUsDto) {
        return adminService.createContactUs(contactUsDto);
    }

    @PutMapping("/contact-us")
    public ResponseEntity<?> updateContactUs(@Valid @RequestBody ContactUsDto contactUsDto) {
        return adminService.updateContactUs(contactUsDto);
    }

    @DeleteMapping("/contact-us/{contactUsId}/field/{fieldId}")
    public ResponseEntity<?> deleteFormField(@PathVariable Long contactUsId, @PathVariable Long fieldId) {
        return adminService.deleteContactFormField(contactUsId, fieldId);
    }

    @PostMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.createAboutUs(dto, file);
    }

    @PutMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.updateAboutUs(dto, file);
    }

    /* To View/Update referral configuration. */
    // Get the current referral configuration.
    @GetMapping("referral-config")
    //@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ReferralConfig> getReferralConfig() {
        return ResponseEntity.ok(referralConfigService.getCurrentConfig());
    }

    // Update Referral Settings (discount, expiry, active/inactive).
    @PutMapping("referral-config/update")
    //@PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ReferralConfig> updateReferralConfig(@Valid @RequestBody ReferralConfigDto dto) {
        return ResponseEntity.ok(referralConfigService.updateReferralConfig(dto));
    }
}
