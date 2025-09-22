package com.rental.serviceimpl;

import com.rental.dto.ErrorResponse;
import com.rental.dto.LoginDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SignupDto;
import com.rental.entity.PasswordResetToken;
import com.rental.entity.Role;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.globalexception.EmailNotFoundException;
import com.rental.globalexception.InvalidTokenException;
import com.rental.repository.PasswordResetTokenRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.AuthService;
import com.rental.service.EmailService;
import com.rental.service.JwtService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepo;
    
    @Autowired 
    private VerificationTokenRepository tokenRepo;
    
    @Autowired 
    private PasswordResetTokenRepository resetTokenRepo;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private JwtService jwtService;

    @Value("${admin.email.domain}")
    private String adminEmails;
    
    private static final Logger logger= LoggerFactory.getLogger(AuthServiceImpl.class);

    @Override
    public ResponseEntity<?> signup(SignupDto dto) {
        String email = dto.getEmail();
        User existingUser = userRepo.findByEmail(email).orElse(null);

        if (existingUser != null && !existingUser.isVerified()) {
            VerificationToken token = tokenRepo.findByUser(existingUser).orElse(null);
            if (token != null && token.getExpiryDate().isBefore(LocalDateTime.now())) {
                tokenRepo.delete(token);
                userRepo.delete(existingUser);
            } else {
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Email exists but not verified. Please check your mail or wait 5 minutes to try again.",
                        null);
            }
        } else if (existingUser != null) {
            return ResponseBuilder.build(HttpStatus.CONFLICT,
                    "Email already registered and verified. Please login.",
                    null);
        }

        User user = new User();
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(email);
        user.setPassword(new BCryptPasswordEncoder().encode(dto.getPassword()));
        user.setVerified(false);

        Set<Role> roles = new HashSet<>();
        roles.add(Role.USER);
        if (Set.of(adminEmails.split(",")).contains(email)) {
            roles.add(Role.ADMIN);
        }
        user.setRoles(roles);
        userRepo.save(user);

        String token = UUID.randomUUID().toString();
        VerificationToken vt=new VerificationToken();
        vt.setToken(token);
        vt.setUser(user);
        vt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        tokenRepo.save(vt);

        emailService.sendVerificationEmail(email, token, roles);
        return ResponseBuilder.build(HttpStatus.CREATED, "Verification email sent", null);
    }

    @Override
    public ResponseEntity<?> login(LoginDto dto) {
        String email = dto.getEmail();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new EmailNotFoundException("Email Doesn't Exist Please Register"));

        if (!user.isVerified()) {
        	 ErrorResponse error = new ErrorResponse(
                     HttpStatus.UNAUTHORIZED.value(),
                     HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                     "Email not verified"
                 );
                 return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
        }

        if (!new BCryptPasswordEncoder().matches(dto.getPassword(), user.getPassword())) {
        	
        	 ErrorResponse error = new ErrorResponse(
                     HttpStatus.UNAUTHORIZED.value(),
                     HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                     "Invalid password"
                 );
                 return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
        }

        String token = jwtService.generateToken(user);
        
        return ResponseBuilder.build(HttpStatus.OK, "Login successful", token);
    }

    @Override
    public ResponseEntity<?> verifyEmail(String token) {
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
        tokenRepo.delete(vt);

        return ResponseBuilder.build(HttpStatus.OK, "Email verified successfully!", null);
    }

//    @Override
//    public ResponseEntity<?> sendResetLink(String email) {
//        User user = userRepo.findByEmail(email)
//                .orElseThrow(() -> new EmailNotFoundException("No user found with that email"));
//
//        if (!user.isVerified()) {
//        	 ErrorResponse error = new ErrorResponse(
//                     HttpStatus.BAD_REQUEST.value(),
//                     HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                     "Email not verified. Cannot reset password."
//                 );
//                 return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//
//        String token = UUID.randomUUID().toString();
//        PasswordResetToken prt =new PasswordResetToken();
//        prt.setToken(token);
//        prt.setUser(user);
//        prt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
//        
//        resetTokenRepo.save(prt);
//
//        emailService.sendResetPasswordEmail(email, token, user.getRoles());
//        return ResponseBuilder.build(HttpStatus.OK, "Reset password link sent", null);
//    }
    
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

        return ResponseBuilder.build(HttpStatus.OK, "Email updated and verified", null);
    }
    
    @Override
    public ResponseEntity<?> resendVerification(String email) {

        Optional<User> optionalUser = userRepo.findByEmail(email);

        //If user doesn't exist
        if(optionalUser.isEmpty()) {
            return ResponseBuilder.build(
                    HttpStatus.NOT_FOUND,
                    "Email doesn't exist. Please register.",
                    null
            );
        }

        //If Existing User
        User user = optionalUser.get();
        //If already verified → return 400.
        if(user.isVerified()) {
            return ResponseBuilder.build(
                    HttpStatus.BAD_REQUEST,
                    "Email is already verified.",
                    null
            );
        }

        // Delete existing verification tokens for the user
        tokenRepo.deleteByUserId(user.getId());

        //create a new token
        String token = UUID.randomUUID().toString();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setToken(token);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(LocalDateTime.now().plusMinutes(5)); //expiry policy 10 Minutes
        tokenRepo.save(verificationToken);

        // Send verification email
        try {
            emailService.sendVerificationEmail(email, token, user.getRoles());
        } catch (Exception e) {
            // In case of any exception, deleting the token from the DB, to not cause the 500 Internal server (Database access error) as Duplicate entry
            tokenRepo.deleteByUserId(user.getId());
            logger.error("Failed to send verification email to: {}",user.getEmail(), e);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Verification email sending failed for "+email+".",
                    null
            );
        }

        return ResponseBuilder.build(
                HttpStatus.OK,
                "Verification link has been resent to "+email+".",
                null
        );
    }
}

