//package com.rental.service;
//
//import java.util.List;
//import org.springframework.http.ResponseEntity;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.entity.User;
//public interface UserService {
//
//     public ResponseEntity<List<ContactUsDto>> getContactUs();
//     
//     public ResponseEntity<String> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto);
//     
//     public ResponseEntity<List<AboutUsDto>> getAboutUs();
//     
//     public ResponseEntity<User> getUser(Long id);
//     
// 	public ResponseEntity<User> getUserByEmail(String email);
// 	
// 	public ResponseEntity<String> updateUserProfile(Long id, UpdateProfileDTO dto);
// 	
// 	public ResponseEntity<String> changeUserPassword(User user, ChangePasswordDTO dto);
//
//}

package com.rental.service;

import java.util.List;
import org.springframework.http.ResponseEntity;
import com.rental.dto.AboutUsDto;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.User;
import jakarta.servlet.http.HttpServletRequest; // Import HttpServletRequest

public interface UserService {

     public ResponseEntity<SuccessResponse> getContactUs(HttpServletRequest request);

     public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto, HttpServletRequest request);

     public ResponseEntity<SuccessResponse> getAboutUs(HttpServletRequest request);

     public ResponseEntity<SuccessResponse> getUser(Long id, HttpServletRequest request);

    public ResponseEntity<SuccessResponse> getUserByEmail(String email, HttpServletRequest request);

    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto, HttpServletRequest request);

    public ResponseEntity<SuccessResponse> changeUserPassword(User user, ChangePasswordDTO dto, HttpServletRequest request);

}