package com.rental.service;

import java.util.List;

import org.springframework.http.ResponseEntity;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.ContactUs;
import com.rental.entity.User;
public interface UserService {

     public ResponseEntity<List<ContactUsDto>> getContactUs();
     
     public ResponseEntity<String> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto);
     
     public ResponseEntity<List<AboutUsDto>> getAboutUs();
     
     public ResponseEntity<User> getUser(Long id);
     
 	public ResponseEntity<User> getUserByEmail(String email);

}
