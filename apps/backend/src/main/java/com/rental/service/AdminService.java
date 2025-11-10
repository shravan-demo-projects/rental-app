package com.rental.service;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface AdminService {
    ResponseEntity<?> createContactUs(ContactUsDto contactUsDto, HttpServletRequest request);
    ResponseEntity<?> updateContactUs(ContactUsDto contactUsDto, HttpServletRequest request);
    ResponseEntity<?> deleteContactFormField(Long contactUsId, Long fieldId, HttpServletRequest request);
    ResponseEntity<?> createAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request);
    ResponseEntity<?> updateAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request);
}