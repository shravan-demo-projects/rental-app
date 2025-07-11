package com.rental.service;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface AdminService {
    ResponseEntity<SuccessResponse> createContactUs(ContactUsDto contactUsDto);
    ResponseEntity<SuccessResponse> updateContactUs(ContactUsDto contactUsDto);
    ResponseEntity<SuccessResponse> deleteContactFormField(Long contactUsId, Long fieldId);
    ResponseEntity<SuccessResponse> createAboutUs(AboutUsDto dto, MultipartFile file);
    ResponseEntity<SuccessResponse> updateAboutUs(AboutUsDto dto, MultipartFile file);
}
