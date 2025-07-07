//package com.rental.serviceimpl;
//
//import java.time.LocalDateTime;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.UUID;
//
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormFieldDto;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.entity.AboutUs;
//import com.rental.entity.ContactFormField;
//import com.rental.entity.ContactFormSubmission;
//import com.rental.entity.ContactUs;
//import com.rental.entity.User;
//import com.rental.entity.VerificationToken;
//import com.rental.repository.AboutUsRepository;
//import com.rental.repository.ContactFormSubmissionRepository;
//import com.rental.repository.ContactUsRepository;
//import com.rental.repository.UserRepository;
//import com.rental.repository.VerificationTokenRepository;
//import com.rental.service.EmailService;
//import com.rental.service.UserService;
//
//import jakarta.transaction.Transactional;
//
//@Service
//public class UserServiceImpl implements UserService {
//    
//    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);
//
//    @Autowired
//    private ContactFormSubmissionRepository contactFormSubmissionRepo;
//    
//    @Autowired
//    private ContactUsRepository contactUsRepo;
//    
//    @Autowired
//    private EmailService emailService;
//    
//    @Autowired
//    private AboutUsRepository aboutUsRepo;
//    
//    @Autowired
//    private UserRepository userRepo;
//    
//    @Autowired
//    private VerificationTokenRepository verificationTokenRepo;
//
//
//    
//    
//    public ResponseEntity<String> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
//        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());
//
//        ContactFormSubmission submission = new ContactFormSubmission();
//        submission.setFirstName(contactFormSubmissionDto.getFirstName());
//        submission.setLastName(contactFormSubmissionDto.getLastName());
//        submission.setEmail(contactFormSubmissionDto.getEmail());
//        submission.setSubject(contactFormSubmissionDto.getSubject());
//        submission.setMessage(contactFormSubmissionDto.getMessage());
//
//        contactFormSubmissionRepo.save(submission);
//        logger.info("Contact form submission saved to database.");
//
//        String fullname = contactFormSubmissionDto.getFirstName() + " " + contactFormSubmissionDto.getLastName();
//
//        emailService.sendContactFormSubmissionToSupport(
//                fullname,
//                contactFormSubmissionDto.getEmail(),
//                contactFormSubmissionDto.getSubject(),
//                contactFormSubmissionDto.getMessage()
//            );
//        logger.info("Contact form submission email sent to support for user: {}", fullname);
//
//        return new ResponseEntity<>("Form submitted successfully", HttpStatus.CREATED);
//    }
//
//
//    public ResponseEntity<List<ContactUsDto>> getContactUs() {
//        logger.info("Fetching all Contact Us entries");
//
//        List<ContactUs> contactUsList = contactUsRepo.findAll();
//        logger.info("Found {} Contact Us entries", contactUsList.size());
//
//        List<ContactUsDto> contactUsDtos = new ArrayList<>();
//
//        for (ContactUs contactUs : contactUsList) {
//            ContactUsDto dto = new ContactUsDto();
//            dto.setTitle(contactUs.getTitle());
//            dto.setSubtitle(contactUs.getSubtitle()); 
//            dto.setEmail(contactUs.getEmail());
//            dto.setAddress(contactUs.getAddress());
//            
//            List<ContactFormFieldDto> fieldDtos = new ArrayList<>();
//            for (ContactFormField field : contactUs.getFormFields()) {
//                ContactFormFieldDto fieldDto = new ContactFormFieldDto();
//                fieldDto.setLabel(field.getLabel());
//                fieldDto.setFieldName(field.getFieldName());
//                fieldDto.setInputType(field.getInputType());
//                fieldDto.setRequired(field.isRequired());
//                fieldDto.setDisplayOrder(field.getDisplayOrder());
//                fieldDtos.add(fieldDto);
//            }
//
//            dto.setFormFields(fieldDtos);
//            contactUsDtos.add(dto);
//        }
//        logger.info("Prepared {} ContactUsDto objects for response", contactUsDtos.size());
//
//        return new ResponseEntity<>(contactUsDtos, HttpStatus.OK);
//    }
//
//
//    public ResponseEntity<List<AboutUsDto>> getAboutUs() {
//        logger.info("Fetching all About Us entries");
//
//        List<AboutUs> listAboutUs = aboutUsRepo.findAll();
//        logger.info("Found {} About Us entries", listAboutUs.size());
//
//        List<AboutUsDto> listAboutUsDtos = new ArrayList<>();
//
//        for (AboutUs aboutUs : listAboutUs) {
//            AboutUsDto aboutUsDto = new AboutUsDto();
//            aboutUsDto.setTitle(aboutUs.getTitle());
//            aboutUsDto.setDescription(aboutUs.getDescription());
//            aboutUsDto.setImage(aboutUs.getImage());
//            aboutUsDto.setOurMission(aboutUs.getOurMission());
//            aboutUsDto.setOurVision(aboutUs.getOurVision());
//            aboutUsDto.setOurStory(aboutUs.getOurStory());
//            listAboutUsDtos.add(aboutUsDto);
//        }
//
//        logger.info("Prepared {} AboutUsDto objects for response", listAboutUsDtos.size());
//
//        return new ResponseEntity<>(listAboutUsDtos, HttpStatus.OK);
//    }
//
//	public ResponseEntity<User> getUser(Long id) {
//		
//		User user=userRepo.findById(id).orElseThrow(()-> new UsernameNotFoundException("User Not Found with the id"));
//		
//		return new ResponseEntity<User>(user,HttpStatus.OK);
//	}
//
//	public ResponseEntity<User> getUserByEmail(String email) {
//		
//        User user=userRepo.findByEmail(email).orElseThrow(()-> new UsernameNotFoundException("User Not Found with the Email"));
//		
//	    return new ResponseEntity<User>(user,HttpStatus.OK);
//		
//	}
//	
//	@Transactional
//	public ResponseEntity<String> updateUserProfile(Long id, UpdateProfileDTO dto) {
//	    User user = userRepo.findById(id)
//	            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//
//	    boolean emailChanged = !user.getEmail().equalsIgnoreCase(dto.getEmail());
//
//	    // Step 1: Check if new email already in use by another verified user
//	    if (emailChanged) {
//	        userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
//	            if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
//	                throw new RuntimeException("Email already in use by another verified account");
//	            }
//	        });
//	    }
//
//	    // Step 2: Update basic info
//	    user.setFirstName(dto.getFirstName());
//	    user.setLastName(dto.getLastName());
//
//	    // Step 3: Email change flow
//	    if (emailChanged) {
//	        user.setVerified(false); // Temporarily unverified
//
//	        // Remove old verification tokens
//	        verificationTokenRepo.deleteAllByUser(user);
//
//	        // Create new token
//	        String token = UUID.randomUUID().toString();
//	        VerificationToken vt = new VerificationToken();
//	        vt.setUser(user);
//	        vt.setToken(token);
//	        vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//	        vt.setNewEmail(dto.getEmail());
//
//	        verificationTokenRepo.save(vt);
//
//	        try {
//	            emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
//	        } catch (Exception e) {
//	            logger.error("Failed to send verification email", e);
//	            return new ResponseEntity<>("Profile updated, but failed to send verification email", HttpStatus.INTERNAL_SERVER_ERROR);
//	        }
//	    }
//
//	    // Step 4: Save updated user
//	    userRepo.save(user);
//
//	    String response = "Profile updated successfully" +
//	            (emailChanged ? " (Verification email sent to new address)" : "");
//
//	    return new ResponseEntity<>(response, HttpStatus.OK);
//	}
//
//	
////	@Transactional
////	public ResponseEntity<String> updateUserProfile(Long id, UpdateProfileDTO dto) {
////	    User user = userRepo.findById(id)
////	            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
////
////	    boolean emailChanged = !user.getEmail().equalsIgnoreCase(dto.getEmail());
////
////	    if (emailChanged) {
////	        userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
////	            if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
////	                throw new RuntimeException("Email already in use by another verified account");
////	            }
////	        });
////	    }
////
////	    user.setFirstName(dto.getFirstName());
////	    user.setLastName(dto.getLastName());
////
////	    if (emailChanged) {
////	        user.setEmail(dto.getEmail());
////	        user.setVerified(false);
////	        
////	        verificationTokenRepo.deleteByUserId(user.getId());
////
////	        
//////	        verificationTokenRepo.deleteAllByUser(user);
////
////	        String token = UUID.randomUUID().toString();
////	        VerificationToken vt = new VerificationToken();
////	        vt.setUser(user);
////	        vt.setToken(token);
////	        vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
////	        vt.setNewEmail(dto.getEmail());
////	        verificationTokenRepo.save(vt);
////
//////	        emailService.sendEmailChangeVerification(user.getEmail(), token, user.getRoles());
////	        
////	        try {
////	            emailService.sendEmailChangeVerification(user.getEmail(), token, user.getRoles());
////	        } catch (Exception e) {
////	            logger.error("Failed to send verification email", e);
////	            return new ResponseEntity<>("Profile updated, but failed to send verification email", HttpStatus.INTERNAL_SERVER_ERROR);
////	        }
////
////	    }
////
////	    userRepo.save(user);
////
////	    String response = "Profile updated successfully"
////	            + (emailChanged ? " (Verification email sent to new address)" : "");
////
////	    return new ResponseEntity<>(response, HttpStatus.OK);
////	}
//
//	
//	public ResponseEntity<String> changeUserPassword(User user, ChangePasswordDTO dto) {
//	    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
//
//	    if (!encoder.matches(dto.getOldPassword(), user.getPassword())) {
//	        return new ResponseEntity<>("Incorrect current password", HttpStatus.BAD_REQUEST);
//	    }
//
//	    user.setPassword(encoder.encode(dto.getNewPassword()));
//	    userRepo.save(user);
//
//	    return new ResponseEntity<>("Password changed successfully", HttpStatus.OK);
//	}
//
//}
//
package com.rental.serviceimpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.rental.dto.AboutUsDto;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.ContactFormFieldDto;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.AboutUs;
import com.rental.entity.ContactFormField;
import com.rental.entity.ContactFormSubmission;
import com.rental.entity.ContactUs;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.repository.AboutUsRepository;
import com.rental.repository.ContactFormSubmissionRepository;
import com.rental.repository.ContactUsRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.EmailService;
import com.rental.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    @Autowired
    private ContactFormSubmissionRepository contactFormSubmissionRepo;

    @Autowired
    private ContactUsRepository contactUsRepo;

    @Autowired
    private EmailService emailService;

    @Autowired
    private AboutUsRepository aboutUsRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private VerificationTokenRepository verificationTokenRepo;


    @Override
    public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto, HttpServletRequest request) {
        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());

        ContactFormSubmission submission = new ContactFormSubmission();
        submission.setFirstName(contactFormSubmissionDto.getFirstName());
        submission.setLastName(contactFormSubmissionDto.getLastName());
        submission.setEmail(contactFormSubmissionDto.getEmail());
        submission.setSubject(contactFormSubmissionDto.getSubject());
        submission.setMessage(contactFormSubmissionDto.getMessage());

        // Save the submission and get the saved entity back
        ContactFormSubmission savedSubmission = contactFormSubmissionRepo.save(submission);
        logger.info("Contact form submission saved to database with ID: {}", savedSubmission.getId());

        String fullname = contactFormSubmissionDto.getFirstName() + " " + contactFormSubmissionDto.getLastName();

        emailService.sendContactFormSubmissionToSupport(
                fullname,
                contactFormSubmissionDto.getEmail(),
                contactFormSubmissionDto.getSubject(),
                contactFormSubmissionDto.getMessage()
            );
        logger.info("Contact form submission email sent to support for user: {}", fullname);

        // Return the saved submission data in the response
        return ResponseBuilder.build(HttpStatus.CREATED, "Form submitted successfully", savedSubmission, request);
    }


    @Override
    public ResponseEntity<SuccessResponse> getContactUs(HttpServletRequest request) {
        logger.info("Fetching all Contact Us entries");

        List<ContactUs> contactUsList = contactUsRepo.findAll();
        logger.info("Found {} Contact Us entries", contactUsList.size());

        List<ContactUsDto> contactUsDtos = new ArrayList<>();

        for (ContactUs contactUs : contactUsList) {
            ContactUsDto dto = new ContactUsDto();
            dto.setTitle(contactUs.getTitle());
            dto.setSubtitle(contactUs.getSubtitle());
            dto.setEmail(contactUs.getEmail());
            dto.setAddress(contactUs.getAddress());

            List<ContactFormFieldDto> fieldDtos = new ArrayList<>();
            for (ContactFormField field : contactUs.getFormFields()) {
                ContactFormFieldDto fieldDto = new ContactFormFieldDto();
                fieldDto.setLabel(field.getLabel());
                fieldDto.setFieldName(field.getFieldName());
                fieldDto.setInputType(field.getInputType());
                fieldDto.setRequired(field.isRequired());
                fieldDto.setDisplayOrder(field.getDisplayOrder());
                fieldDtos.add(fieldDto);
            }

            dto.setFormFields(fieldDtos);
            contactUsDtos.add(dto);
        }
        logger.info("Prepared {} ContactUsDto objects for response", contactUsDtos.size());

        return ResponseBuilder.build(HttpStatus.OK, "Contact Us data fetched successfully", contactUsDtos, request);
    }


    @Override
    public ResponseEntity<SuccessResponse> getAboutUs(HttpServletRequest request) {
        logger.info("Fetching all About Us entries");

        List<AboutUs> listAboutUs = aboutUsRepo.findAll();
        logger.info("Found {} About Us entries", listAboutUs.size());

        List<AboutUsDto> listAboutUsDtos = new ArrayList<>();

        for (AboutUs aboutUs : listAboutUs) {
            AboutUsDto aboutUsDto = new AboutUsDto();
            aboutUsDto.setTitle(aboutUs.getTitle());
            aboutUsDto.setDescription(aboutUs.getDescription());
            aboutUsDto.setImage(aboutUs.getImage());
            aboutUsDto.setOurMission(aboutUs.getOurMission());
            aboutUsDto.setOurVision(aboutUs.getOurVision());
            aboutUsDto.setOurStory(aboutUs.getOurStory());
            listAboutUsDtos.add(aboutUsDto);
        }

        logger.info("Prepared {} AboutUsDto objects for response", listAboutUsDtos.size());

        return ResponseBuilder.build(HttpStatus.OK, "About Us data fetched successfully", listAboutUsDtos, request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getUser(Long id, HttpServletRequest request) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));

        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", user, request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getUserByEmail(String email, HttpServletRequest request) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));

        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", user, request);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto, HttpServletRequest request) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        boolean emailChanged = !user.getEmail().equalsIgnoreCase(dto.getEmail());

        // Step 1: Check if new email already in use by another verified user
        if (emailChanged) {
            userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
                if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
                    throw new RuntimeException("Email already in use by another verified account");
                }
            });
        }

        // Step 2: Update basic info
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        // For email change, we don't set user.setEmail(dto.getEmail()) here,
        // it will be updated only after successful email verification.
        // The new email is stored in VerificationToken.

        // Step 3: Email change flow
        if (emailChanged) {
            user.setVerified(false); // Temporarily unverified

            // Remove old verification tokens
            verificationTokenRepo.deleteAllByUser(user);

            // Create new token
            String token = UUID.randomUUID().toString();
            VerificationToken vt = new VerificationToken();
            vt.setUser(user);
            vt.setToken(token);
            vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
            vt.setNewEmail(dto.getEmail()); // Store the new email in the token

            verificationTokenRepo.save(vt);

            try {
                emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
            } catch (Exception e) {
                logger.error("Failed to send verification email", e);
                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Profile updated, but failed to send verification email", null, request);
            }
        }

        // Step 4: Save updated user
        // Note: The actual email on the User object isn't changed here if emailChanged is true,
        // it remains the old one until verification is complete.
        // However, other profile details (first name, last name) are updated.
        User updatedUser = userRepo.save(user); // Get the saved user object

        String responseMessage = "Profile updated successfully" +
                (emailChanged ? " (Verification email sent to new address)" : "");

        // Return the updated user data in the response
        return ResponseBuilder.build(HttpStatus.OK, responseMessage, updatedUser, request);
    }

    @Override
    public ResponseEntity<SuccessResponse> changeUserPassword(User user, ChangePasswordDTO dto, HttpServletRequest request) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        if (!encoder.matches(dto.getOldPassword(), user.getPassword())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Incorrect current password", null, request);
        }

        user.setPassword(encoder.encode(dto.getNewPassword()));
        User updatedUser = userRepo.save(user); // Get the saved user object

        // To avoid exposing the password hash, you might want to return a DTO
        // or a filtered version of the user object here.
        // For simplicity, returning null for data as password change usually doesn't return user object.
        return ResponseBuilder.build(HttpStatus.OK, "Password changed successfully", null, request);
    }
}