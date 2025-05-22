package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rental.entity.ContactFormSubmission;
import com.rental.entity.ContactUs;
import com.rental.serviceimpl.UserContactUsServiceImpl;
import com.rental.serviceimpl.UserServiceImpl;

@RestController
@RequestMapping("/user")
@PreAuthorize("hasAuthority('USER')")
public class UserController {

	@Autowired
	private UserContactUsServiceImpl userContactUsService;
	
	@GetMapping("/getcontactsettings")
	public ResponseEntity<ContactUs> getContactSettings() {
		return userContactUsService.getContactSettings();
	}
	
	@PostMapping("/submitcontactus")
	public ResponseEntity<ContactFormSubmission> contactFormSubmission(@RequestBody ContactFormSubmission contactFormSubmission){
		return userContactUsService.contactFormSubmission(contactFormSubmission);
	}

	
	
}