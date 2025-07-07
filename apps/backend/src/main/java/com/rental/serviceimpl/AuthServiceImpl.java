//package com.rental.serviceimpl;
//
//import java.time.LocalDateTime;
//import java.util.HashSet;
//import java.util.Set;
//import java.util.UUID;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.stereotype.Service;
//import com.rental.entity.PasswordResetToken;
//import com.rental.entity.Role;
//import com.rental.entity.User;
//import com.rental.entity.VerificationToken;
//import com.rental.repository.PasswordResetTokenRepository;
//import com.rental.repository.UserRepository;
//import com.rental.repository.VerificationTokenRepository;
//import com.rental.service.AuthService;
//import com.rental.service.EmailService;
//import com.rental.service.JwtService;
//
//import jakarta.transaction.Transactional;
//
//@Service
//public class AuthServiceImpl implements AuthService{
//
//    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);
//
//    @Autowired
//    private UserRepository userRepo;
//
//    @Autowired
//    private VerificationTokenRepository tokenRepo;
//
//    @Autowired
//    private PasswordResetTokenRepository resetTokenRepo;
//
//    @Autowired
//    private EmailService emailService;
//
//    @Autowired
//    private JwtService jwtService;
//
//    @Value("${admin.email.domain}")
//    private String adminEmails;
//
//    public ResponseEntity<String> signup(String firstName, String lastName, String email, String password) {
//        logger.info("Attempting signup for email: {}", email);
//
//        User existingUser = userRepo.findByEmail(email).orElse(null);
//
//        if (existingUser != null && !existingUser.isVerified()) {
//            VerificationToken token = tokenRepo.findByUser(existingUser)
//                .orElse(null);
//
//            if (token != null && token.getExpiryDate().isBefore(LocalDateTime.now())) {
//                logger.info("Deleting expired token and user: {}", email);
//                tokenRepo.delete(token);
//                userRepo.delete(existingUser);
//            } else {
//                throw new RuntimeException("Email already exists but not verified. Check your mail or wait 5 minutes and signup again.");
//            }
//        }
//        else if (existingUser != null) {
//            throw new RuntimeException("Email is already registered and verified. Please login.");
//        }
//
//        User user = new User();
//        user.setFirstName(firstName);
//        user.setLastName(lastName);
//        user.setEmail(email);
//        user.setPassword(new BCryptPasswordEncoder().encode(password));
//        user.setVerified(false);
//
//        Set<Role> roles = new HashSet<>();
//        roles.add(Role.USER);
//        
//        Set<String> adminEmailSet = Set.of(adminEmails.split(","));
//        
//        if (adminEmailSet.contains(email)) {
//            roles.add(Role.ADMIN);
//        }
//        user.setRoles(roles);
//
//        userRepo.save(user);
//
//        String token = UUID.randomUUID().toString();
//        VerificationToken vt = new VerificationToken();
//        vt.setToken(token);
//        vt.setUser(user);
//        vt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
//        
//        tokenRepo.save(vt);
//        
//
//        emailService.sendVerificationEmail(email, token, roles);
//        
//        
//
//
//        logger.info("Verification email sent to: {}", email);
//        return new ResponseEntity<>("Verification email sent", HttpStatus.CREATED);
//    }
//
//    public ResponseEntity<String> login(String email, String password) {
//        logger.info("Attempting login for email: {}", email);
//
//        User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("Email Doesn't Exist Please Register"));
//
//        if (!user.isVerified()) {
//            logger.warn("Email not verified for: {}", email);
//            throw new RuntimeException("Email not verified");
//        }
//
//        if (!new BCryptPasswordEncoder().matches(password, user.getPassword())) {
//            logger.warn("Invalid password attempt for email: {}", email);
//            throw new RuntimeException("Invalid password");
//        }
//
//        String token = jwtService.generateToken(user);
//        logger.info("Login successful for email: {}", email);
//        return new ResponseEntity<>(token, HttpStatus.OK);
//    }
//    
//    
//    public ResponseEntity<String> verifyEmail(String token) {
//        VerificationToken vt = tokenRepo.findByToken(token).orElse(null);
//
//        if (vt == null) {
//            return new ResponseEntity<>(
//                "This verification link has already been used or is invalid. Please check your email or try logging in.",
//                HttpStatus.BAD_REQUEST
//            );
//        }
//
//        if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
//            tokenRepo.delete(vt);
//            return new ResponseEntity<>(
//                "This verification link has expired. Please sign up again to receive a new link.",
//                HttpStatus.BAD_REQUEST
//            );
//        }
//
//        User user = vt.getUser();
//
//        if (user.isVerified()) {
//            tokenRepo.delete(vt);
//            return new ResponseEntity<>(
//                "Email is already verified. Please log in.",
//                HttpStatus.OK
//            );
//        }
//
//        user.setVerified(true);
//        userRepo.save(user);
//        tokenRepo.delete(vt);
//
//        String jwtToken = jwtService.generateToken(user);
//        
//        return new ResponseEntity<>("Email verified successfully! You can now log in. JWT: " + jwtToken, HttpStatus.OK);
//    }
//      
//      public ResponseEntity<String> sendResetLink(String email) {
//    	    User user = userRepo.findByEmail(email)
//    	            .orElseThrow(() -> new RuntimeException("No user found with that email"));
//
//    	    if (!user.isVerified()) {
//    	        throw new RuntimeException("Email not verified. Cannot reset password.");
//    	    }
//
//    	    String token = UUID.randomUUID().toString();
//    	    PasswordResetToken prt = new PasswordResetToken();
//    	    prt.setToken(token);
//    	    prt.setUser(user);
//    	    prt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
//    	    resetTokenRepo.save(prt);
//
//    	    
//    	    emailService.sendResetPasswordEmail(email, token, user.getRoles());
//
//    	    return new ResponseEntity<>("Reset password link sent successfully", HttpStatus.OK);
//    	}
//
//    
//      
//     
//      public ResponseEntity<String> resetPassword(String token, String newPassword) {
//    	    PasswordResetToken prt = resetTokenRepo.findByToken(token)
//    	            .orElseThrow(() -> new RuntimeException("Invalid token for Password Reset"));
//
//    	    if (prt.getExpiryDate().isBefore(LocalDateTime.now())) {
//    	        throw new RuntimeException("Token expired for Password Reset");
//    	    }
//
//    	    User user = prt.getUser();
//
//    	    if (!user.isVerified()) {
//    	        throw new RuntimeException("Email not verified. Cannot reset password.");
//    	    }
//
//    	    user.setPassword(new BCryptPasswordEncoder().encode(newPassword));
//    	    userRepo.save(user);
//
//    	    resetTokenRepo.delete(prt);
//
//    	    return new ResponseEntity<>("Password reset successfully", HttpStatus.OK);
//    	}
//      
//      @Override
//      @Transactional
//      public ResponseEntity<String> verifyUpdatedEmail(String token) {
//          VerificationToken vt = tokenRepo.findByToken(token)
//              .orElseThrow(() -> new RuntimeException("Invalid token"));
//
//          if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
//              return new ResponseEntity<>("Token expired", HttpStatus.BAD_REQUEST);
//          }
//
//          User user = vt.getUser();
//          user.setEmail(vt.getNewEmail());
//          user.setVerified(true);
//
//          userRepo.save(user);
//          tokenRepo.delete(vt);
//
//          return new ResponseEntity<>("Email updated and verified successfully", HttpStatus.OK);
//      }
//
//      
////      @Override
////      public ResponseEntity<String> verifyUpdatedEmail(String token) {
////          VerificationToken vt = tokenRepo.findByToken(token).orElse(null);
////
////          if (vt == null) {
////              return new ResponseEntity<>("Invalid or already used token.", HttpStatus.BAD_REQUEST);
////          }
////
////          if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
////              tokenRepo.delete(vt);
////              return new ResponseEntity<>("Token expired. Please update your email again to receive a new verification link.", HttpStatus.BAD_REQUEST);
////          }
////
////          String newEmail = vt.getNewEmail();
////          User user = vt.getUser();
////
////          if (newEmail == null || newEmail.isBlank()) {
////              return new ResponseEntity<>("No new email associated with this token.", HttpStatus.BAD_REQUEST);
////          }
////
////          user.setEmail(newEmail);
////          userRepo.save(user);
////          tokenRepo.delete(vt);
////
////          return new ResponseEntity<>("Email updated and verified successfully!", HttpStatus.OK);
////      }
//
//}


package com.rental.serviceimpl;

import com.rental.dto.LoginDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SignupDto;
import com.rental.entity.PasswordResetToken;
import com.rental.entity.Role;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.repository.PasswordResetTokenRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.AuthService;
import com.rental.service.EmailService;
import com.rental.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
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

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    @Autowired private UserRepository userRepo;
    @Autowired private VerificationTokenRepository tokenRepo;
    @Autowired private PasswordResetTokenRepository resetTokenRepo;
    @Autowired private EmailService emailService;
    @Autowired private JwtService jwtService;

    @Value("${admin.email.domain}")
    private String adminEmails;

    @Override
    public ResponseEntity<?> signup(SignupDto dto, HttpServletRequest request) {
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
                        null, request);
            }
        } else if (existingUser != null) {
            return ResponseBuilder.build(HttpStatus.CONFLICT,
                    "Email already registered and verified. Please login.",
                    null, request);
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
        return ResponseBuilder.build(HttpStatus.CREATED, "Verification email sent", null, request);
    }

    @Override
    public ResponseEntity<?> login(LoginDto dto, HttpServletRequest request) {
        String email = dto.getEmail();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Email Doesn't Exist Please Register"));

        if (!user.isVerified()) {
            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Email not verified", null, request);
        }

        if (!new BCryptPasswordEncoder().matches(dto.getPassword(), user.getPassword())) {
            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Invalid password", null, request);
        }

        String token = jwtService.generateToken(user);
        return ResponseBuilder.build(HttpStatus.OK, "Login successful", token, request);
    }

    @Override
    public ResponseEntity<?> verifyEmail(String token, HttpServletRequest request) {
        VerificationToken vt = tokenRepo.findByToken(token).orElse(null);
        if (vt == null) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid or already used token", null, request);
        }
        if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
            tokenRepo.delete(vt);
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Token expired. Please signup again.", null, request);
        }

        User user = vt.getUser();
        user.setVerified(true);
        userRepo.save(user);
        tokenRepo.delete(vt);

        return ResponseBuilder.build(HttpStatus.OK, "Email verified successfully!", null, request);
    }

    @Override
    public ResponseEntity<?> sendResetLink(String email, HttpServletRequest request) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("No user found with that email"));

        if (!user.isVerified()) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Email not verified. Cannot reset password.", null, request);
        }

        String token = UUID.randomUUID().toString();
        PasswordResetToken prt =new PasswordResetToken();
        prt.setToken(token);
        prt.setUser(user);
        prt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        
        resetTokenRepo.save(prt);

        emailService.sendResetPasswordEmail(email, token, user.getRoles());
        return ResponseBuilder.build(HttpStatus.OK, "Reset password link sent", null, request);
    }

    @Override
    public ResponseEntity<?> resetPassword(String token, String newPassword, HttpServletRequest request) {
        PasswordResetToken prt = resetTokenRepo.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid token for password reset"));

        if (prt.getExpiryDate().isBefore(LocalDateTime.now())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Reset token expired", null, request);
        }

        User user = prt.getUser();
        user.setPassword(new BCryptPasswordEncoder().encode(newPassword));
        userRepo.save(user);
        resetTokenRepo.delete(prt);

        return ResponseBuilder.build(HttpStatus.OK, "Password reset successful", null, request);
    }

    @Override
    @Transactional
    public ResponseEntity<?> verifyUpdatedEmail(String token, HttpServletRequest request) {
        VerificationToken vt = tokenRepo.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid token"));

        if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Token expired", null, request);
        }

        User user = vt.getUser();
        user.setEmail(vt.getNewEmail());
        user.setVerified(true);
        userRepo.save(user);
        tokenRepo.delete(vt);

        return ResponseBuilder.build(HttpStatus.OK, "Email updated and verified", null, request);
    }
}

