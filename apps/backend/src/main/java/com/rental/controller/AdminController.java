package com.rental.controller;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.ContactUs;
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
    
    @GetMapping("/contact-us/details")
    public ResponseEntity<List<ContactUsDto>> getAllContactUs() {
        return adminService.getAllContactUs();
    }    
    
    @DeleteMapping("/contact-us/{contactUsId}/field/{fieldId}")
    public ResponseEntity<String> deleteFormField(@PathVariable Long contactUsId, @PathVariable Long fieldId) {
        return adminService.deleteContactFormField(contactUsId, fieldId);
    }
    
    @PostMapping(value="/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> createAboutUs(
            @RequestPart("aboutUsDto") AboutUsDto dto,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return adminService.createAboutUs(dto, file);
    }
    
    
  @PutMapping(value = "/about-us", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<String> updateAboutUs(
          @RequestPart("aboutUsDto") AboutUsDto dto,
          @RequestPart(value = "file", required = false) MultipartFile file) {
      return adminService.updateAboutUs(dto, file);
  }
    
    
    @GetMapping("/about-us/details")
    public ResponseEntity<List<AboutUsDto>> getAllAboutUs(){
    	return adminService.getAllAboutUs();
    }

}
