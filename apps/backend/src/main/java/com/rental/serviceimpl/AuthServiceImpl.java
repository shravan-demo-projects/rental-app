package com.rental.serviceimpl;

import java.time.LocalDateTime;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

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

@Service
public class AuthServiceImpl implements AuthService{

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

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

    public ResponseEntity<String> signup(String firstName, String lastName, String phoneNumber, String email, String password) {
        logger.info("Attempting signup for email: {}", email);

        User existingUser = userRepo.findByEmail(email).orElse(null);

        if (existingUser != null && !existingUser.isVerified()) {
            VerificationToken token = tokenRepo.findByUser(existingUser)
                .orElse(null);

            if (token != null && token.getExpiryDate().isBefore(LocalDateTime.now())) {
                logger.info("Deleting expired token and user: {}", email);
                tokenRepo.delete(token);
                userRepo.delete(existingUser);
            } else {
                throw new RuntimeException("Email already exists but not verified. Check your mail or wait until token expires.");
            }
        }

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPhoneNumber(phoneNumber);
        user.setEmail(email);
        user.setPassword(new BCryptPasswordEncoder().encode(password));
        user.setVerified(false);

        Set<Role> roles = new HashSet<>();
        roles.add(Role.USER);
        
        Set<String> adminEmailSet = Set.of(adminEmails.split(","));
        
        if (adminEmailSet.contains(email)) {
            roles.add(Role.ADMIN);
        }
        user.setRoles(roles);

        userRepo.save(user);

        String token = UUID.randomUUID().toString();
        VerificationToken vt = new VerificationToken();
        vt.setToken(token);
        vt.setUser(user);
        vt.setExpiryDate(LocalDateTime.now().plusHours(1));
        
        tokenRepo.save(vt);

        emailService.sendVerificationEmail(email, token, roles);


        logger.info("Verification email sent to: {}", email);
        return new ResponseEntity<>("Verification email sent", HttpStatus.CREATED);
    }

    public ResponseEntity<String> login(String email, String password) {
        logger.info("Attempting login for email: {}", email);

        User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("Invalid email"));

        if (!user.isVerified()) {
            logger.warn("Email not verified for: {}", email);
            throw new RuntimeException("Email not verified");
        }

        if (!new BCryptPasswordEncoder().matches(password, user.getPassword())) {
            logger.warn("Invalid password attempt for email: {}", email);
            throw new RuntimeException("Invalid password");
        }

        String token = jwtService.generateToken(user);
        logger.info("Login successful for email: {}", email);
        return new ResponseEntity<>(token, HttpStatus.OK);
    }
    
    

        public ResponseEntity<String> verifyEmail(String token) {
	    VerificationToken vt = tokenRepo.findByToken(token)
	        .orElseThrow(() -> new RuntimeException("Invalid token for Verification"));


	    if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
	        throw new RuntimeException("Token expired for Verification");
	    }

	    User user = vt.getUser();
	    user.setVerified(true);
	    userRepo.save(user);
	    
	    tokenRepo.delete(vt);
	    
	    String jwtToken=jwtService.generateToken(user);
	    
	    return new ResponseEntity<>(jwtToken,HttpStatus.OK);

	}
        

     
      
      public ResponseEntity<String> sendResetLink(String email) {
    	    User user = userRepo.findByEmail(email)
    	            .orElseThrow(() -> new RuntimeException("No user found with that email"));

    	    if (!user.isVerified()) {
    	        throw new RuntimeException("Email not verified. Cannot reset password.");
    	    }

    	    String token = UUID.randomUUID().toString();
    	    PasswordResetToken prt = new PasswordResetToken();
    	    prt.setToken(token);
    	    prt.setUser(user);
    	    prt.setExpiryDate(LocalDateTime.now().plusMinutes(60));
    	    resetTokenRepo.save(prt);

    	    emailService.sendResetPasswordEmail(email, token, user.getRoles());

    	    return new ResponseEntity<>("Reset password link sent successfully", HttpStatus.OK);
    	}

    
      
     
      public ResponseEntity<String> resetPassword(String token, String newPassword) {
    	    PasswordResetToken prt = resetTokenRepo.findByToken(token)
    	            .orElseThrow(() -> new RuntimeException("Invalid token for Password Reset"));

    	    if (prt.getExpiryDate().isBefore(LocalDateTime.now())) {
    	        throw new RuntimeException("Token expired for Password Reset");
    	    }

    	    User user = prt.getUser();

    	    if (!user.isVerified()) {
    	        throw new RuntimeException("Email not verified. Cannot reset password.");
    	    }

    	    user.setPassword(new BCryptPasswordEncoder().encode(newPassword));
    	    userRepo.save(user);

    	    resetTokenRepo.delete(prt);

    	    return new ResponseEntity<>("Password reset successfully", HttpStatus.OK);
    	}

    
    

}
