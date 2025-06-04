package com.rental.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.serviceimpl.AdminServiceImpl;

import jakarta.validation.Valid;

@RestController
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminController {

    @Autowired
    private AdminServiceImpl adminService;
    
    
    @PostMapping("/contact-us")
    public ResponseEntity<String> createContactUs(@Valid @RequestBody ContactUsDto contactUsDto){
    	return adminService.createContactUs(contactUsDto);
    }
    
    @PutMapping("/contact-us")
    public ResponseEntity<String> updateContactUs(@Valid @RequestBody ContactUsDto contactUsDto){
    	return adminService.updateContactUs(contactUsDto);
    }
    
    
    @DeleteMapping("/contact-us/{contactUsId}/field/{fieldId}")
    public ResponseEntity<String> deleteFormField(@PathVariable Long contactUsId, @PathVariable Long fieldId) {
        return adminService.deleteContactFormField(contactUsId, fieldId);
    }

    
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> createAboutUs(
            @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.createAboutUs(dto, file);
    }
    
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateAboutUs(
            @PathVariable Long id,
            @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.updateAboutUs(id, dto, file);
    }

}
