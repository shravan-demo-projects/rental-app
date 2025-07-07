//package com.rental.service;
//
//import java.util.List;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.multipart.MultipartFile;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ContactUsDto;
//
//public interface AdminService {
//
//	public ResponseEntity<String> createContactUs(ContactUsDto contactUsDto);
//	
//	public ResponseEntity<String> updateContactUs(ContactUsDto contactUsDto);
//	
//	public ResponseEntity<String> deleteContactFormField(Long contactUsId, Long fieldId);
//	
//	public ResponseEntity<String> createAboutUs(AboutUsDto dto, MultipartFile file);
//	
//	public ResponseEntity<List<AboutUsDto>> getAllAboutUs();
//	
//	public ResponseEntity<List<ContactUsDto>> getAllContactUs();
//	
//    public ResponseEntity<String> updateAboutUs(AboutUsDto dto, MultipartFile file);
//}


// AdminService.java
package com.rental.service;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface AdminService {
    ResponseEntity<SuccessResponse> createContactUs(ContactUsDto contactUsDto, HttpServletRequest request);
    ResponseEntity<SuccessResponse> updateContactUs(ContactUsDto contactUsDto, HttpServletRequest request);
    ResponseEntity<SuccessResponse> deleteContactFormField(Long contactUsId, Long fieldId, HttpServletRequest request);
    ResponseEntity<SuccessResponse> createAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request);
    ResponseEntity<SuccessResponse> updateAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request);
}
