package com.rental.serviceimpl;

import com.google.zxing.WriterException;
import com.rental.dto.Confirm2FARequest;
import com.rental.dto.Confirm2FAResponse;
import com.rental.dto.ErrorResponse;

import com.rental.dto.LoginDto;
import com.rental.dto.MfaChallengeResponse;
import com.rental.dto.MfaVerifyRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SignupDto;
import com.rental.dto.TwoFactorInitResponse;
import com.rental.entity.MfaChallenge;
import com.rental.entity.PasswordResetToken;
import com.rental.entity.RecoveryCode;
import com.rental.entity.Role;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import com.rental.globalexception.EmailNotFoundException;
import com.rental.globalexception.InvalidMfaCodeException;
import com.rental.globalexception.InvalidTokenException;
import com.rental.globalexception.MfaChallengeExpiredException;
import com.rental.globalexception.MfaChallengeNotFoundException;
import com.rental.repository.MfaChallengeRepository;
import com.rental.repository.PasswordResetTokenRepository;
import com.rental.repository.RecoveryCodeRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.AuthService;
import com.rental.service.EmailService;
import com.rental.service.JwtService;
import com.rental.service.ReferralService;
import com.rental.util.AuditLogger;
import com.rental.util.QrCodeUtil;
import com.rental.util.TotpUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

//==============

import com.rental.dto.*;
import com.rental.globalexception.*;
@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private VerificationTokenRepository tokenRepo;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepo;

    @Autowired
    private MfaChallengeRepository mfaChallengeRepo;

    @Autowired
    private EmailService emailService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ReferralService referralService;

    @Value("${admin.email.domain}")
    private String adminEmails;    
   
    @Autowired
    private RecoveryCodeRepository recoveryCodeRepo;
    
    @Autowired
    private AuditLogger audit;

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    @Override
    public ResponseEntity<?> signup(SignupDto dto) {
        String email = dto.getEmail();
        User existingUser = userRepo.findByEmail(email).orElse(null);

        if (existingUser != null && !existingUser.isVerified()) {
            VerificationToken token = tokenRepo.findByUser(existingUser).orElse(null);
            if (token != null && token.getExpiryDate().isBefore(LocalDateTime.now())) {
                // previous unverified signup expired -> clean up and allow reuse
                tokenRepo.delete(token);
                userRepo.delete(existingUser);
            } else {
                return ResponseBuilder.build(
                        HttpStatus.CONFLICT,
                        "Email exists but not verified. Please check your mail or wait 5 minutes to try again.",
                        null
                );
            }
        } else if (existingUser != null) {
            return ResponseBuilder.build(
                    HttpStatus.CONFLICT,
                    "Email already registered and verified. Please login.",
                    null
            );
        }

        User user = new User();
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(email);
        user.setPassword(new BCryptPasswordEncoder().encode(dto.getPassword()));
        user.setVerified(false);

        // base role(s)
        Set<Role> roles = new HashSet<>();
        roles.add(Role.USER);

        // auto-admin for allowlisted addresses
        if (Set.of(adminEmails.split(",")).contains(email)) {
            roles.add(Role.ADMIN);
        }

        user.setRoles(roles);
        userRepo.save(user);

        String token = UUID.randomUUID().toString();
        VerificationToken vt = new VerificationToken();
        vt.setToken(token);
        vt.setUser(user);
        vt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        
        // Store referral code if provided
        if (dto.getReferralCode() != null && !dto.getReferralCode().isBlank()) {
            vt.setReferralCode(dto.getReferralCode());
        }
        
        tokenRepo.save(vt);

        emailService.sendVerificationEmail(email, token, roles);

        logger.info("SIGNUP email={} created userId={} verified={}",
                email, user.getId(), user.isVerified());

        return ResponseBuilder.build(HttpStatus.CREATED, "Verification email sent", null);
    }
    
    @Override
    public ResponseEntity<?> verifyEmail(String token, String referralCode) {
        VerificationToken vt = tokenRepo.findByToken(token).orElse(null);
        if (vt == null) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    "Invalid or already used token"
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }
        if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
            tokenRepo.delete(vt);
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    "Token expired. Please signup again."
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        User user = vt.getUser();
        user.setVerified(true);
        userRepo.save(user);
        
        // Get referral code from either the parameter or the stored token
        String referralCodeToUse = referralCode;
        if ((referralCodeToUse == null || referralCodeToUse.isBlank()) && vt.getReferralCode() != null) {
            referralCodeToUse = vt.getReferralCode();
        }
        
        tokenRepo.delete(vt);

        // If referral code is provided, complete the referral by creating coupons
        if (referralCodeToUse != null && !referralCodeToUse.isBlank()) {
            try {
                referralService.completeReferral(user.getEmail(), referralCodeToUse);
            } catch (Exception e) {
                logger.warn("Failed to complete referral for user={} referrer={} err={}",
                        user.getEmail(), referralCodeToUse, e.getMessage());
                // Don't fail email verification if referral completion fails
            }
        }

        logger.info("EMAIL_VERIFY success userId={} email={}", user.getId(), user.getEmail());

        return ResponseBuilder.build(HttpStatus.OK, "Email verified successfully!", null);
    }

    @Override
    public ResponseEntity<?> sendResetLink(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new EmailNotFoundException("No user found with that email"));

        if (!user.isVerified()) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    "Email not verified. Cannot reset password."
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        String token = UUID.randomUUID().toString();
        Optional<PasswordResetToken> existingToken = resetTokenRepo.findByUser(user);

        PasswordResetToken prt;
        if (existingToken.isPresent()) {
            prt = existingToken.get();
            prt.setToken(token);
            prt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        } else {
            prt = new PasswordResetToken();
            prt.setToken(token);
            prt.setUser(user);
            prt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        }

        resetTokenRepo.save(prt);

        emailService.sendResetPasswordEmail(email, token, user.getRoles());

        logger.info("RESET_LINK sent userId={} email={}", user.getId(), user.getEmail());

        return ResponseBuilder.build(HttpStatus.OK, "Reset password link sent", null);
    }

    @Override
    public ResponseEntity<?> resetPassword(String token, String newPassword) {
        PasswordResetToken prt = resetTokenRepo.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid token for password reset"));

        if (prt.getExpiryDate().isBefore(LocalDateTime.now())) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    "Reset token expired"
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        User user = prt.getUser();
        user.setPassword(new BCryptPasswordEncoder().encode(newPassword));
        userRepo.save(user);
        resetTokenRepo.delete(prt);

        logger.info("PASSWORD_RESET success userId={} email={}", user.getId(), user.getEmail());

        return ResponseBuilder.build(HttpStatus.OK, "Password reset successful", null);
    }

    @Override
    @Transactional
    public ResponseEntity<?> verifyUpdatedEmail(String token) {
        VerificationToken vt = tokenRepo.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid token"));

        if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    "Token expired"
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        User user = vt.getUser();
        user.setEmail(vt.getNewEmail());
        user.setVerified(true);
        userRepo.save(user);
        tokenRepo.delete(vt);

        logger.info("EMAIL_UPDATE_VERIFY success userId={} newEmail={}",
                user.getId(),
                user.getEmail());

        return ResponseBuilder.build(HttpStatus.OK, "Email updated and verified", null);
    }

    @Override
    public ResponseEntity<?> resendVerification(String email) {
        Optional<User> optionalUser = userRepo.findByEmail(email);

        if (optionalUser.isEmpty()) {
            return ResponseBuilder.build(
                    HttpStatus.NOT_FOUND,
                    "Email doesn't exist. Please register to create an account.",
                    null
            );
        }
        User user = optionalUser.get();

        if (user.isVerified()) {
            return ResponseBuilder.build(
                    HttpStatus.BAD_REQUEST,
                    "Email is already verified.",
                    null
            );
        }

        // cleanup old tokens
        tokenRepo.deleteByUserId(user.getId());

        String token = UUID.randomUUID().toString();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setToken(token);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        tokenRepo.save(verificationToken);

        try {
            emailService.sendVerificationEmail(email, token, user.getRoles());
        } catch (Exception e) {
            tokenRepo.deleteByUserId(user.getId());
            logger.error("RESEND_VERIFICATION failed email={} err={}", user.getEmail(), e.toString(), e);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Verification email sending failed for " + email + ".",
                    null
            );
        }

        logger.info("RESEND_VERIFICATION success email={}", email);

        return ResponseBuilder.build(
                HttpStatus.OK,
                "Verification link has been resent to " + email + ".",
                null
        );
    }
    
        /**
         * Helper: load current authenticated user based on SecurityContext email.
         * Assumes SecurityContext is populated by JWT filter BEFORE calling these methods.
         */
        private User getCurrentUserOrThrow() {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            return userRepo.findByEmail(email)
                    .orElseThrow(() -> new EmailNotFoundException("Authenticated user not found"));
        }

        /**
         * Step 1 of login:
         * - Check email/password
         * - Check verified
         * - If 2FA disabled -> issue JWT
         * - If 2FA enabled -> create MfaChallenge and return requires2FA (NO JWT YET)
         */
        @Override
        public ResponseEntity<?> login(LoginDto dto, HttpServletRequest request) {
            final String email = dto.getEmail();
            logger.info("LOGIN attempt email={}", email);

            User user = userRepo.findByEmail(email)
                    .orElseThrow(() -> new EmailNotFoundException("Email doesn't exist. Please register."));

            if (!user.isVerified()) {
                logger.warn("LOGIN blocked: email={} not verified", email);
                return ResponseBuilder.build(
                        HttpStatus.UNAUTHORIZED,
                        "Email not verified",
                        null
                );
            }

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            if (!encoder.matches(dto.getPassword(), user.getPassword())) {
                logger.warn("LOGIN blocked: email={} invalid password", email);
                return ResponseBuilder.build(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid password",
                        null
                );
            }

            // no 2FA -> normal login
            if (!user.isTwoFactorEnabled()) {
                String token = jwtService.generateToken(user);
                logger.info("LOGIN success email={} userId={} 2FA=OFF -> JWT issued",
                        email, user.getId());
                return ResponseBuilder.build(HttpStatus.OK, "Login successful", token);
            }

            // 2FA enabled -> create MFA challenge
            String challengeToken = UUID.randomUUID().toString();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiresAt = now.plusMinutes(5);

            MfaChallenge challenge = new MfaChallenge();
            challenge.setChallengeToken(challengeToken);
            challenge.setUser(user);
            challenge.setCreatedAt(now);
            challenge.setExpiresAt(expiresAt);
            challenge.setConsumed(false);

            if (request != null) {
                challenge.setIpAddress(request.getRemoteAddr());
                challenge.setUserAgent(request.getHeader("User-Agent"));
            }

            mfaChallengeRepo.save(challenge);

            logger.info("LOGIN 2FA_REQUIRED email={} userId={} challengeToken={} expiresAt={}",
                    email, user.getId(), challengeToken, expiresAt);

            MfaChallengeResponse body = new MfaChallengeResponse(
                    true,
                    user.getId(),
                    challengeToken,
                    "2FA code required"
            );

            return ResponseBuilder.build(HttpStatus.OK, "2FA required", body);
        }

        /**
         * Step 2 of login for 2FA-enabled accounts:
         * Client calls with:
         *  { challengeToken, code? , recoveryCode? }
         *
         * We accept either:
         * - TOTP code (from Google Authenticator/Authy)
         * - recoveryCode (one-time backup)
         *
         * If valid -> consume challenge, issue JWT.
         */
        @Override
        @Transactional
        public ResponseEntity<?> verifyMfa(MfaVerifyRequest req, HttpServletRequest request) {

            final String challengeTokenFromClient = req.getChallengeToken();
            final String totpFromClient = req.getCode();
            final String recoveryFromClient = req.getRecoveryCode();

            logger.info("MFA_VERIFY attempt challengeToken={}", challengeTokenFromClient);

            if ((totpFromClient == null || totpFromClient.isBlank()) &&
                (recoveryFromClient == null || recoveryFromClient.isBlank())) {
                throw new BadMfaRequestException("Either 'code' or 'recoveryCode' must be provided");
            }

            MfaChallenge challenge = mfaChallengeRepo.findByChallengeToken(challengeTokenFromClient)
                    .orElseThrow(() -> new MfaChallengeNotFoundException("Invalid or unknown challenge token"));

            // already consumed?
            if (challenge.isConsumed()) {
                logger.warn("MFA_VERIFY denied token={} reason=already_consumed", challengeTokenFromClient);
                challenge.setConsumed(true);
                mfaChallengeRepo.save(challenge);
                throw new MfaChallengeExpiredException("Challenge already used. Please login again.");
            }

            // expired?
            if (challenge.getExpiresAt().isBefore(LocalDateTime.now())) {
                logger.warn("MFA_VERIFY denied token={} reason=expired expAt={}",
                        challengeTokenFromClient, challenge.getExpiresAt());
                challenge.setConsumed(true);
                mfaChallengeRepo.save(challenge);
                throw new MfaChallengeExpiredException("MFA challenge expired. Please login again.");
            }

            User user = challenge.getUser();
            if (user == null) {
                logger.error("MFA_VERIFY failed token={} reason=no_user", challengeTokenFromClient);
                throw new MfaChallengeNotFoundException("User not found for this challenge");
            }

            // If user disabled 2FA in the meantime or secret missing -> treat invalid
            if (!user.isTwoFactorEnabled() ||
                user.getTwoFactorSecret() == null ||
                user.getTwoFactorSecret().isBlank()) {

                logger.warn("MFA_VERIFY aborted: userId={} twoFactorEnabled={} secretPresent={}",
                        user.getId(),
                        user.isTwoFactorEnabled(),
                        user.getTwoFactorSecret() != null && !user.getTwoFactorSecret().isBlank()
                );

                challenge.setConsumed(true);
                mfaChallengeRepo.save(challenge);

                throw new MfaChallengeExpiredException("2FA no longer active. Please login again.");
            }

            boolean ok = false;

            // 1) try TOTP first if provided
            if (totpFromClient != null && !totpFromClient.isBlank()) {
                ok = TotpUtil.verifyCodeWithDrift(
                        user.getTwoFactorSecret(),
                        totpFromClient
                );
            }

            // 2) if not ok yet and recovery code provided, try recovery
            if (!ok && recoveryFromClient != null && !recoveryFromClient.isBlank()) {
                ok = tryUseRecoveryCode(user, recoveryFromClient);
            }

            if (!ok) {
                logger.warn("MFA_VERIFY denied token={} userId={} reason=bad_code_or_recovery",
                        challengeTokenFromClient, user.getId());
                throw new InvalidMfaCodeException("Invalid 2FA code or recovery code");
            }

            // success -> consume this challenge
            challenge.setConsumed(true);
            mfaChallengeRepo.save(challenge);

            // mint final JWT
            String jwt = jwtService.generateToken(user);

            logger.info("MFA_VERIFY success userId={} token={} ip={} uaLen={}",
                    user.getId(),
                    challengeTokenFromClient,
                    request != null ? request.getRemoteAddr() : null,
                    request != null && request.getHeader("User-Agent") != null
                            ? request.getHeader("User-Agent").length()
                            : 0
            );

            return ResponseBuilder.build(HttpStatus.OK, "Login successful", jwt);
        }

        /**
         * Called by logged-in user BEFORE 2FA is enabled.
         * Flow:
         * - generate temp secret
         * - build otpauth:// URI
         * - build QR as data URI
         * - store temp secret in DB
         * - return secret + QR to frontend
         */
        @Override
        @Transactional
        public ResponseEntity<?> initTwoFactor() {
            User user = getCurrentUserOrThrow();

            if (user.isTwoFactorEnabled()) {
                throw new TwoFactorAlreadyEnabledException("2FA already enabled");
            }

            // generate new temp secret
            String tempSecret = TotpUtil.generateBase32Secret();
            user.setTwoFactorTempSecret(tempSecret);
            userRepo.save(user);

            // build otpauth URI
            String otpUri = TotpUtil.buildOtpAuthUri(
                    tempSecret,
                    user.getEmail(),
                    "WheelchairRental" // issuer label in the authenticator app
            );

            // generate QR data URI
            String dataUri;
            try {
                dataUri = QrCodeUtil.generatePngDataUri(otpUri, 256);
            } catch (IOException | WriterException e) {
                logger.error("initTwoFactor QR generation failed userId={} err={}",
                        user.getId(), e.toString(), e);
                throw new TwoFactorSetupException("Failed to generate QR code", e);
            }

            TwoFactorInitResponse resp = new TwoFactorInitResponse(
                    tempSecret,
                    dataUri,
                    "Scan this QR in Google Authenticator / Authy / Microsoft Authenticator, " +
                    "then call /auth/2fa/confirm with the 6-digit code."
            );

            logger.info("2FA_INIT userId={} tempSecretGenerated", user.getId());

            return ResponseBuilder.build(HttpStatus.OK, "2FA setup initiated", resp);
        }

//        @Override
//        @Transactional
//        public ResponseEntity<?> confirmTwoFactor(Confirm2FARequest dto) {
//            // load current authenticated user
//            User user = getCurrentUserOrThrow();
//
//            // guard: already enabled
//            if (user.isTwoFactorEnabled()) {
//                throw new TwoFactorAlreadyEnabledException("2FA already enabled");
//            }
//
//            // ensure we have a pending temp secret
//            String tempSecret = user.getTwoFactorTempSecret();
//            if (tempSecret == null || tempSecret.isBlank()) {
//                throw new TwoFactorNotEnabledException("No pending 2FA setup. Call /auth/2fa/init first.");
//            }
//
//            // verify the provided 6-digit TOTP against the temp secret (allow small drift)
//            boolean valid = TotpUtil.verifyCodeWithDrift(tempSecret, dto.getCode());
//            if (!valid) {
//                logger.warn("2FA_CONFIRM denied userId={} reason=invalid_totp", user.getId());
//                throw new InvalidMfaCodeException("Invalid 2FA code. Please try again.");
//            }
//
//            // Promote temp secret to permanent and persist BEFORE generating recovery codes
//            user.setTwoFactorSecret(tempSecret);
//            user.setTwoFactorEnabled(true);
//            user.setTwoFactorTempSecret(null);
//            userRepo.save(user);
//
//            // generate new recovery codes (plain) + save hashed - returned plain codes shown ONCE
//            List<String> plainCodes = generateAndStoreRecoveryCodes(user);
//
//            // Audit: record that the user enabled 2FA. Do this after persistence and in a safe try/catch.
//            try {
//                audit.logForUser(
//                        user,
//                        AuditAction.MFA_ENABLED,
//                        AuditStatus.SUCCESS,
//                        "Enabled 2FA (confirmed TOTP)",
//                        null // no HttpServletRequest available in this method
//                );
//            } catch (Exception ex) {
//                // Do not fail the request if auditing fails; just log for diagnostics.
//                logger.warn("AUDIT logging failed for MFA enable userId={} err={}", user.getId(), ex.toString());
//            }
//
//            // build response (plain recovery codes shown once)
//            Confirm2FAResponse resp = new Confirm2FAResponse(
//                    "2FA enabled successfully. Store these recovery codes in a safe place.",
//                    plainCodes
//            );
//
//            logger.info("2FA_CONFIRM success userId={} enabled=true", user.getId());
//
//            return ResponseBuilder.build(HttpStatus.OK, "2FA enabled", resp);
//        }
        
        
        @Override
        @Transactional
        public ResponseEntity<?> confirmTwoFactor(Confirm2FARequest dto, HttpServletRequest request) {
            // load current authenticated user
            User user = getCurrentUserOrThrow();

            // guard: already enabled
            if (user.isTwoFactorEnabled()) {
                throw new com.rental.globalexception.TwoFactorAlreadyEnabledException("2FA already enabled");
            }

            // ensure we have a pending temp secret
            String tempSecret = user.getTwoFactorTempSecret();
            if (tempSecret == null || tempSecret.isBlank()) {
                throw new com.rental.globalexception.TwoFactorNotEnabledException("No pending 2FA setup. Call /auth/2fa/init first.");
            }

            // verify the provided 6-digit TOTP against the temp secret (allow small drift)
            boolean valid = com.rental.util.TotpUtil.verifyCodeWithDrift(tempSecret, dto.getCode());
            if (!valid) {
                logger.warn("2FA_CONFIRM denied userId={} reason=invalid_totp", user.getId());
                throw new com.rental.globalexception.InvalidMfaCodeException("Invalid 2FA code. Please try again.");
            }

            // Promote temp secret to permanent and persist BEFORE generating recovery codes
            user.setTwoFactorSecret(tempSecret);
            user.setTwoFactorEnabled(true);
            user.setTwoFactorTempSecret(null);
            userRepo.save(user);

            // generate new recovery codes (plain) + save hashed - returned plain codes shown ONCE
            List<String> plainCodes = generateAndStoreRecoveryCodes(user);

            // Audit: record that the user enabled 2FA. Pass HttpServletRequest so IP and UA are captured
            try {
                audit.logForUser(
                        user,
                        AuditAction.MFA_ENABLED,
                        AuditStatus.SUCCESS,
                        "Enabled 2FA (confirmed TOTP)",
                        request // pass request so AuditLogger can extract IP / UA
                );
            } catch (Exception ex) {
                logger.warn("AUDIT logging failed for MFA enable userId={} err={}", user.getId(), ex.toString());
            }

            Confirm2FAResponse resp = new Confirm2FAResponse(
                    "2FA enabled successfully. Store these recovery codes in a safe place.",
                    plainCodes
            );

            logger.info("2FA_CONFIRM success userId={} enabled=true", user.getId());

            return ResponseBuilder.build(HttpStatus.OK, "2FA enabled", resp);
        }

        
        
        //====================
        
        
        

        /**
         * Try to match and consume one valid (unused) recovery code.
         */
        private boolean tryUseRecoveryCode(User user, String recoveryPlain) {
            List<RecoveryCode> activeCodes = recoveryCodeRepo.findByUserAndUsedFalse(user);
            if (activeCodes.isEmpty()) {
                return false;
            }

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            for (RecoveryCode rc : activeCodes) {
                if (encoder.matches(recoveryPlain, rc.getCodeHash())) {
                    // mark used
                    rc.setUsed(true);
                    recoveryCodeRepo.save(rc);
                    logger.info("MFA_VERIFY used recovery code userId={} codeId={}", user.getId(), rc.getId());
                    return true;
                }
            }
            return false;
        }

        /**
         * Create e.g. 8 random recovery codes (10-char alphanumeric),
         * hash them with BCrypt, store them as not used.
         * Return the PLAINS to the caller.
         */
        private List<String> generateAndStoreRecoveryCodes(User user) {
            List<String> plainCodes = new ArrayList<>();
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            SecureRandom rnd = new SecureRandom();

            for (int i = 0; i < 8; i++) {
                String raw = randomRecoveryCode(rnd, 10);
                plainCodes.add(raw);

                RecoveryCode rc = new RecoveryCode();
                rc.setUser(user);
                rc.setCodeHash(encoder.encode(raw));
                rc.setUsed(false);
                rc.setCreatedAt(LocalDateTime.now());

                recoveryCodeRepo.save(rc);
            }
            return plainCodes;
        }

        /**
         * Generate a single recovery code like "A9F3K2Z8Q1"
         */
        private String randomRecoveryCode(SecureRandom rnd, int length) {
            final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // avoid lookalikes like 0,O,1,I
            StringBuilder sb = new StringBuilder(length);
            for (int i=0; i<length; i++) {
                int idx = rnd.nextInt(chars.length());
                sb.append(chars.charAt(idx));
            }
            return sb.toString();
        }
        
        /**
         * Return current user's 2FA status and how many unused recovery codes exist.
         * This lets the frontend render:
         * - "2FA is ON" or "2FA is OFF"
         * - "You currently have N recovery codes left"
         */
        @Override
        public ResponseEntity<?> twoFactorStatus() {
            User user = getCurrentUserOrThrow();

            boolean enabled = user.isTwoFactorEnabled();
            int remaining = 0;
            if (enabled) {
                remaining = recoveryCodeRepo.countByUserAndUsedFalse(user);
            }

            TwoFactorStatusResponse resp = new TwoFactorStatusResponse(enabled, remaining);

            return ResponseBuilder.build(HttpStatus.OK, "2FA status", resp);
        }

        /**
         * Regenerate a fresh set of recovery codes for a user who already has 2FA enabled.
         * - Deletes all old codes.
         * - Generates new ones.
         * - Returns plaintext ONCE.
         */
        @Override
        @Transactional
        public ResponseEntity<?> regenerateRecoveryCodes() {
            User user = getCurrentUserOrThrow();

            if (!user.isTwoFactorEnabled()) {
                throw new TwoFactorNotEnabledException("2FA is not enabled for this account.");
            }

            // nuke old codes
            recoveryCodeRepo.deleteByUser(user);

            // new batch
            List<String> newCodes = generateAndStoreRecoveryCodes(user);

            RegenerateRecoveryCodesResponse resp = new RegenerateRecoveryCodesResponse(
                    "Recovery codes regenerated. Store these safely.",
                    newCodes
            );

            logger.info("2FA_REGEN_RECOVERY userId={}", user.getId());

            return ResponseBuilder.build(HttpStatus.OK, "Recovery codes regenerated", resp);
        }

        /**
         * Allow user to fully disable 2FA.
         * - Clear twoFactorEnabled
         * - Clear secrets
         * - Delete recovery codes
         */
        @Override
        @Transactional
        public ResponseEntity<?> disableTwoFactor() {
            User user = getCurrentUserOrThrow();

            if (!user.isTwoFactorEnabled()) {
                throw new TwoFactorNotEnabledException("2FA is already disabled.");
            }

            user.setTwoFactorEnabled(false);
            user.setTwoFactorSecret(null);
            user.setTwoFactorTempSecret(null);
            userRepo.save(user);

            recoveryCodeRepo.deleteByUser(user);

            logger.info("2FA_DISABLED userId={}", user.getId());

            return ResponseBuilder.build(HttpStatus.OK, "2FA disabled", null);
        }

        
    }
