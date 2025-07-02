package com.rental.service;

import org.springframework.http.ResponseEntity;

public interface AuthService {
	
	    ResponseEntity<String> signup(String firstName, String lastName, String email, String password);
	    ResponseEntity<String> login(String email, String password);
	    ResponseEntity<String> verifyEmail(String token);
	    ResponseEntity<String> sendResetLink(String email);
	    ResponseEntity<String> resetPassword(String token, String newPassword);
	    
	    ResponseEntity<String> verifyUpdatedEmail(String token);

	


}
