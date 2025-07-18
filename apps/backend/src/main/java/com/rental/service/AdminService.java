package com.rental.service;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface AdminService {
    ResponseEntity<?> createContactUs(ContactUsDto contactUsDto);
    ResponseEntity<?> updateContactUs(ContactUsDto contactUsDto);
    ResponseEntity<?> deleteContactFormField(Long contactUsId, Long fieldId);
    ResponseEntity<?> createAboutUs(AboutUsDto dto, MultipartFile file);
    ResponseEntity<?> updateAboutUs(AboutUsDto dto, MultipartFile file);
}
