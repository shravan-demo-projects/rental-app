package com.rental.service;

import org.springframework.http.ResponseEntity;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.User;

public interface UserService {

     public ResponseEntity<SuccessResponse> getContactUs();

     public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto);

     public ResponseEntity<SuccessResponse> getAboutUs();

     public ResponseEntity<SuccessResponse> getUser(Long id);

    public ResponseEntity<SuccessResponse> getUserByEmail(String email);

    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto);

//    public ResponseEntity<SuccessResponse> changeUserPassword(User user, ChangePasswordDTO dto);
    public ResponseEntity<?> changeUserPassword(User user, ChangePasswordDTO dto);
//    public ResponseEntity<SuccessResponse> changeUserPassword(User user, ChangePasswordDTO dto);
    
    
    
//    public ResponseEntity<SuccessResponse> resendEmailChangeVerification(User user);


}