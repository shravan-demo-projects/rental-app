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

    ResponseEntity<?> signup(SignupDto dto);
    ResponseEntity<?> login(LoginDto dto);
    ResponseEntity<?> verifyEmail(String token);
    ResponseEntity<?> sendResetLink(String email);
    ResponseEntity<?> resetPassword(String token, String newPassword);
    ResponseEntity<?> verifyUpdatedEmail(String token);
}
