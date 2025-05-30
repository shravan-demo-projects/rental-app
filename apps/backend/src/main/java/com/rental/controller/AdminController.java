package com.rental.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.serviceimpl.AdminServiceImpl;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/admin")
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

    
    @PostMapping("/about-us")
    public ResponseEntity<String> createAboutUs(@Valid @RequestBody AboutUsDto aboutUsDto){
    	return adminService.createAboutUs(aboutUsDto);
    }
    
    @PutMapping("/about-us")
    public ResponseEntity<String> updateAboutUs(@Valid @RequestBody AboutUsDto aboutUsDto){
    	return adminService.updateAboutUs(aboutUsDto);
    }
    
    
}
