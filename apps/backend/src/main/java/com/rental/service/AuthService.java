package com.rental.service;

import com.rental.dto.Confirm2FARequest;
import com.rental.dto.LoginDto;
import com.rental.dto.MfaVerifyRequest;
import com.rental.dto.SignupDto;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;

public interface AuthService {

    ResponseEntity<?> signup(SignupDto dto);

//    ResponseEntity<?> login(LoginDto dto, HttpServletRequest request);
//
//    ResponseEntity<?> verifyMfa(MfaVerifyRequest req, HttpServletRequest request);

    ResponseEntity<?> verifyEmail(String token, String referralCode);

    ResponseEntity<?> sendResetLink(String email);

    ResponseEntity<?> resetPassword(String token, String newPassword);

    ResponseEntity<?> verifyUpdatedEmail(String token);

    ResponseEntity<?> resendVerification(String email);
    
    /**
     * Step 1 login (email+password). Might return JWT OR might return 2FA challenge.
     */
    ResponseEntity<?> login(LoginDto dto, HttpServletRequest request);

    /**
     * Step 2 login (2FA). Client provides challengeToken + TOTP or recovery code.
     * Returns JWT if successful.
     */
    ResponseEntity<?> verifyMfa(MfaVerifyRequest req, HttpServletRequest request);

    /**
     * Start 2FA setup for the currently authenticated user.
     * Returns QR code data URI and secret for manual typing.
     */
    ResponseEntity<?> initTwoFactor();

    /**
     * Confirm 2FA with first TOTP code.
     * Permanently enables 2FA, generates recovery codes.
     */
//    ResponseEntity<?> confirmTwoFactor(Confirm2FARequest dto);
    
    public ResponseEntity<?> confirmTwoFactor(Confirm2FARequest dto, HttpServletRequest request);
    
    
    ResponseEntity<?> twoFactorStatus();
    ResponseEntity<?> regenerateRecoveryCodes();
    ResponseEntity<?> disableTwoFactor();

}
