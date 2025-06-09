package com.rental.service;


import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;

import jakarta.validation.Valid;

public interface AdminService {

	public ResponseEntity<String> createContactUs(@Valid ContactUsDto contactUsDto);
	
	public ResponseEntity<String> updateContactUs(@Valid ContactUsDto contactUsDto);
	
//	public ResponseEntity<String> createAboutUs(@Valid AboutUsDto aboutUsDto);
	
	public ResponseEntity<String> createAboutUs(AboutUsDto dto, MultipartFile file);
	
//	public ResponseEntity<String> updateAboutUs(Long id, AboutUsDto dto, MultipartFile file);
	
	public ResponseEntity<List<AboutUsDto>> getAllAboutUs();
	
	public ResponseEntity<List<ContactUsDto>> getAllContactUs();
	
	 public ResponseEntity<String> updateAboutUs(AboutUsDto dto, MultipartFile file);
	
//	public ResponseEntity<String> updateAboutUs(@Valid AboutUsDto aboutUsDto); 

}
