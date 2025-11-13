package com.rental.controller;

import com.rental.dto.*;
import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.ReferralConfig;
import com.rental.service.ReferralConfigService;
import com.rental.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
public class AdminController {

    @Autowired
    private ReferralConfigService referralConfigService;

    @Autowired
    private AdminService adminService;

    @PostMapping("/contact-us")
    @PreAuthorize("@rbac.has('CONTACT_US_CREATE')")
    public ResponseEntity<?> createContactUs(@Valid @RequestBody ContactUsDto contactUsDto,
                                             HttpServletRequest request) {
        return adminService.createContactUs(contactUsDto, request);
    }

    @PutMapping("/contact-us")
    @PreAuthorize("@rbac.has('CONTACT_US_UPDATE')")
    public ResponseEntity<?> updateContactUs(@Valid @RequestBody ContactUsDto contactUsDto,
                                             HttpServletRequest request) {
        return adminService.updateContactUs(contactUsDto, request);
    }

    @DeleteMapping("/contact-us/{contactUsId}/field/{fieldId}")
    @PreAuthorize("@rbac.has('CONTACT_US_DELETE')")
    public ResponseEntity<?> deleteFormField(@PathVariable Long contactUsId,
                                             @PathVariable Long fieldId,
                                             HttpServletRequest request) {
        return adminService.deleteContactFormField(contactUsId, fieldId, request);
    }

    @PostMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@rbac.has('ABOUT_US_CREATE')")
    public ResponseEntity<?> createAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file,
            HttpServletRequest request) {
        return adminService.createAboutUs(dto, file, request);
    }

    @PutMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@rbac.has('ABOUT_US_UPDATE')")
    public ResponseEntity<?> updateAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file,
            HttpServletRequest request) {
        return adminService.updateAboutUs(dto, file, request);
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
