package com.rental.controller;

import com.rental.dto.*;
import com.rental.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@Valid @RequestBody SignupDto signupDto) {
        return authService.signup(signupDto);
    }

    @GetMapping("/verify-token")
    public ResponseEntity<?> verifyToken(@RequestParam String token,
                                         @RequestParam(required = false) String referralCode) {
        return authService.verifyEmail(token, referralCode);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordDto dto) {
        return authService.sendResetLink(dto.getEmail());
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordDto dto) {
        return authService.resetPassword(dto.getToken(), dto.getNewPassword());
    }

    @GetMapping("/verify-updated-email")
    public ResponseEntity<?> verifyUpdatedEmail(@RequestParam String token) {
        return authService.verifyUpdatedEmail(token);
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<?> resendVerification(@RequestParam String email){
        return authService.resendVerification(email);
    }
    
    /**
     * STEP 1 LOGIN:
     * - Validates email/password
     * - If 2FA disabled -> returns JWT
     * - If 2FA enabled  -> returns requires2FA + challengeToken (NO JWT YET)
     */
    @PostMapping("/signin")
    public ResponseEntity<?> login(@Valid @RequestBody LoginDto loginDto,
                                   HttpServletRequest request) {
        return authService.login(loginDto, request);
    }

    /**
     * STEP 2 LOGIN (2FA accounts only):
     * - Client sends {challengeToken, code? recoveryCode?}
     * - If valid -> returns final JWT
     */
    @PostMapping("/verify-mfa")
    public ResponseEntity<?> verifyMfa(@Valid @RequestBody MfaVerifyRequest mfaRequest,
                                       HttpServletRequest request) {
        return authService.verifyMfa(mfaRequest, request);
    }

    /**
     * BEGIN 2FA SETUP (must already be logged in with JWT):
     * - Generates temp secret
     * - Returns QR code + secret
     */
    @PostMapping("/2fa/init")
    public ResponseEntity<?> initTwoFactor() {
        return authService.initTwoFactor();
    }
   
    
    @PostMapping("/2fa/confirm")
    public ResponseEntity<?> confirmTwoFactor(@Valid @RequestBody Confirm2FARequest dto,
                                              HttpServletRequest request) {
        return authService.confirmTwoFactor(dto, request);
    }


    @GetMapping("/2fa/status")
    public ResponseEntity<?> twoFactorStatus() {
        return authService.twoFactorStatus();
    }

    @PostMapping("/2fa/recovery/regenerate")
    public ResponseEntity<?> regenerateRecoveryCodes() {
        return authService.regenerateRecoveryCodes();
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<?> disableTwoFactor() {
        return authService.disableTwoFactor();
    }
    
}
