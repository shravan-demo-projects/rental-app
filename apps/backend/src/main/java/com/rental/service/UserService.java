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

     public ResponseEntity<SuccessResponse> getContactUs();

     public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto);

     public ResponseEntity<SuccessResponse> getAboutUs();

     public ResponseEntity<SuccessResponse> getUser(Long id);

    public ResponseEntity<SuccessResponse> getUserByEmail(String email);

    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto);

    public ResponseEntity<SuccessResponse> changeUserPassword(User user, ChangePasswordDTO dto);

}