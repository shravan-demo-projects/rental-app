package com.rental.controller;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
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
    public ResponseEntity<SuccessResponse> createContactUs(@Valid @RequestBody ContactUsDto contactUsDto) {
        return adminService.createContactUs(contactUsDto);
    }

    @PutMapping("/contact-us")
    public ResponseEntity<SuccessResponse> updateContactUs(@Valid @RequestBody ContactUsDto contactUsDto) {
        return adminService.updateContactUs(contactUsDto);
    }

    @DeleteMapping("/contact-us/{contactUsId}/field/{fieldId}")
    public ResponseEntity<SuccessResponse> deleteFormField(@PathVariable Long contactUsId, @PathVariable Long fieldId) {
        return adminService.deleteContactFormField(contactUsId, fieldId);
    }

    @PostMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SuccessResponse> createAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.createAboutUs(dto, file);
    }

    @PutMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SuccessResponse> updateAboutUs(
            @Valid @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.updateAboutUs(dto, file);
    }
}
