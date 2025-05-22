package com.rental.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rental.serviceimpl.UserServiceImpl;

import jakarta.validation.Valid;


@RestController
@RequestMapping("/auth")
public class AuthController {
  @Autowired
  UserServiceImpl userService;

 
  @PostMapping("/signup")
  public ResponseEntity<String> signup(@Valid @RequestBody Map<String, String> req) {
    return ResponseEntity.ok(userService.signup(req.get("name"), req.get("email"), req.get("password")));
  }


  @GetMapping("/verify-token")
  public ResponseEntity<String> verifyToken(@RequestParam String token) {
    try {
        userService.verifyEmail(token);
        return ResponseEntity.ok("Email verified");
    } catch (RuntimeException e) {
        return ResponseEntity.badRequest().body("Verification failed: " + e.getMessage());
    }
  }

  @PostMapping("/signin")
  public ResponseEntity<String> login(@Valid @RequestBody Map<String, String> req) {
    return ResponseEntity.ok(userService.login(req.get("email"), req.get("password")));
  }
  @PostMapping("/forgot-password")
  public ResponseEntity<String> forgotPassword(@RequestBody Map<String, String> req) {
      userService.sendResetLink(req.get("email"));
      return ResponseEntity.ok("Reset link sent to email if it exists.");
  }

 
  
  @PostMapping("/reset-password")
  public ResponseEntity<String> resetPassword(@RequestBody Map<String, String> req) {
      userService.resetPassword(req.get("token"), req.get("newPassword"));
      return ResponseEntity.ok("Password reset successfully");
  }
  
  
  
  
}