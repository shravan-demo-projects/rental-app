package com.rental.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.User;
import com.rental.serviceimpl.UserServiceImpl;

import jakarta.validation.Valid;

@RestController
@PreAuthorize("hasAuthority('USER')")
public class UserController {

	@Autowired
	private UserServiceImpl userService;
	
	
	@GetMapping("/contact-us")
	public ResponseEntity<List<ContactUsDto>> getContactUs() {
	    return userService.getContactUs();
	}

	
	   @PostMapping("/contact-us/submit")
	   @PreAuthorize("hasAuthority('USER')")
	   public ResponseEntity<String> contactFormSubmission(@Valid @RequestBody ContactFormSubmissionDto contactFormSubmissionDto) {
		    return userService.contactFormSubmission(contactFormSubmissionDto);
		}
	   
	   @GetMapping("/about-us")
	   public ResponseEntity<List<AboutUsDto>> getAboutUs(){
		   
		   return userService.getAboutUs();
	   }
	   
	 


}