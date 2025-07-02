package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.rental.dto.ForgotPasswordDto;
import com.rental.dto.LoginDto;
import com.rental.dto.ResetPasswordDto;
import com.rental.dto.SignupDto;
import com.rental.service.AuthService;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/auth")
public class AuthController {
	
	@Autowired
	private AuthService authService;
	
	    @PostMapping("/signup")
	    public ResponseEntity<String> signup(@Valid @RequestBody SignupDto signupDTO) {
	    	
	    return authService.signup(signupDTO.getFirstName(),signupDTO.getLastName(), signupDTO.getEmail(),signupDTO.getPassword());
	       
	    }

	    @PostMapping("/signin")
	    public ResponseEntity<String> login(@Valid @RequestBody LoginDto loginDTO) {
	    	
	        return authService.login(loginDTO.getEmail(),loginDTO.getPassword());
	        
	    }
	    
	    @GetMapping("/verify-token")
	    public ResponseEntity<String> verifyToken(@RequestParam String token) {
	     
	        return authService.verifyEmail(token);
	        
	    }


	    @PostMapping("/forgot-password")
	    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordDto forgotPasswordDto) {
	       return authService.sendResetLink(forgotPasswordDto.getEmail());
	      
	    }
	    
	    @PostMapping("/reset-password")
	    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordDto resetPasswordDto) {
	    	
	      return authService.resetPassword(resetPasswordDto.getToken(),resetPasswordDto.getNewPassword());
	        
	    }

	    
	    @GetMapping("/verify-updated-email")
	    public ResponseEntity<String> verifyUpdatedEmail(@RequestParam String token) {
	        return authService.verifyUpdatedEmail(token);
	    }

  
	
  
  
}