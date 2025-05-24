package com.rental.service;


import org.springframework.http.ResponseEntity;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;

import jakarta.validation.Valid;

public interface AdminService {

	public ResponseEntity<String> createContactUs(@Valid ContactUsDto contactUsDto);
	
	public ResponseEntity<String> updateContactUs(@Valid ContactUsDto contactUsDto);
	
	public ResponseEntity<String> createAboutUs(@Valid AboutUsDto aboutUsDto);
	
	public ResponseEntity<String> updateAboutUs(@Valid AboutUsDto aboutUsDto); 

}
