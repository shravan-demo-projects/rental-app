package com.rental.service;

import com.rental.dto.LoginDto;
import com.rental.dto.SignupDto;
import org.springframework.http.ResponseEntity;

public interface AuthService {

    ResponseEntity<?> signup(SignupDto dto);
    ResponseEntity<?> login(LoginDto dto);
    ResponseEntity<?> verifyEmail(String token);
    ResponseEntity<?> sendResetLink(String email);
    ResponseEntity<?> resetPassword(String token, String newPassword);
    ResponseEntity<?> verifyUpdatedEmail(String token);
    ResponseEntity<?> resendVerification(String email);
}
