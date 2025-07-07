//package com.rental.service;
//
//import org.springframework.http.ResponseEntity;
//
//public interface AuthService {
//	
//	    ResponseEntity<String> signup(String firstName, String lastName, String email, String password);
//	    ResponseEntity<String> login(String email, String password);
//	    ResponseEntity<String> verifyEmail(String token);
//	    ResponseEntity<String> sendResetLink(String email);
//	    ResponseEntity<String> resetPassword(String token, String newPassword);
//	    
//	    ResponseEntity<String> verifyUpdatedEmail(String token);
//}


package com.rental.service;

import com.rental.dto.LoginDto;
import com.rental.dto.SignupDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

public interface AuthService {

    ResponseEntity<?> signup(SignupDto dto, HttpServletRequest request);
    ResponseEntity<?> login(LoginDto dto, HttpServletRequest request);
    ResponseEntity<?> verifyEmail(String token, HttpServletRequest request);
    ResponseEntity<?> sendResetLink(String email, HttpServletRequest request);
    ResponseEntity<?> resetPassword(String token, String newPassword, HttpServletRequest request);
    ResponseEntity<?> verifyUpdatedEmail(String token, HttpServletRequest request);
}
