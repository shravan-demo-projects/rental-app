//package com.rental.serviceimpl;
//
//import java.time.Duration;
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
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormFieldDto;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.ErrorResponse;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.dto.UserProfileDto;
//import com.rental.entity.AboutUs;
//import com.rental.entity.ContactFormField;
//import com.rental.entity.ContactFormSubmission;
//import com.rental.entity.ContactUs;
//import com.rental.entity.User;
//import com.rental.entity.VerificationToken;
//import com.rental.globalexception.EmailAlreadyInUseException;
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
//    @Autowired
//    private PasswordEncoder passwordEncoder;
//
//    @Override
//    public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
//        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());
//
//        ContactFormSubmission submission = new ContactFormSubmission();
//        submission.setFirstName(contactFormSubmissionDto.getFirstName());
//        submission.setLastName(contactFormSubmissionDto.getLastName());
//        submission.setEmail(contactFormSubmissionDto.getEmail());
//        submission.setSubject(contactFormSubmissionDto.getSubject());
//        submission.setMessage(contactFormSubmissionDto.getMessage());
//
//        ContactFormSubmission savedSubmission = contactFormSubmissionRepo.save(submission);
//        logger.info("Contact form submission saved to database with ID: {}", savedSubmission.getId());
//
//        String fullname = contactFormSubmissionDto.getFirstName() + " " + contactFormSubmissionDto.getLastName();
//
//        emailService.sendContactFormSubmissionToSupport(
//            fullname,
//            contactFormSubmissionDto.getEmail(),
//            contactFormSubmissionDto.getSubject(),
//            contactFormSubmissionDto.getMessage()
//        );
//        logger.info("Contact form submission email sent to support for user: {}", fullname);
//
//        return ResponseBuilder.build(HttpStatus.CREATED, "Form submitted successfully", savedSubmission);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getContactUs() {
//        logger.info("Fetching all Contact Us entries");
//
//        List<ContactUs> contactUsList = contactUsRepo.findAll();
//        logger.info("Found {} Contact Us entries", contactUsList.size());
//
//        List<ContactUsDto> contactUsDtos = new ArrayList<>();
//
//        for (ContactUs contactUs : contactUsList) {
//            ContactUsDto dto = new ContactUsDto();
//            dto.setId(contactUs.getId());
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
//        return ResponseBuilder.build(HttpStatus.OK, "Contact Us data fetched successfully", contactUsDtos);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAboutUs() {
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
//        return ResponseBuilder.build(HttpStatus.OK, "About Us data fetched successfully", listAboutUsDtos);
//    }
//
//    private UserProfileDto toDto(User u) {
//        return new UserProfileDto(
//            u.getId(),
//            u.getFirstName(),
//            u.getLastName(),
//            u.getEmail(),
//            u.isVerified(),
//            u.getRoles()
//        );
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUser(Long id) {
//        User user = userRepo.findById(id)
//            .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", toDto(user));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUserByEmail(String email) {
//        User user = userRepo.findByEmail(email)
//            .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", toDto(user));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
//        User user = userRepo.findById(id)
//            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//
//        boolean emailChanged = dto.getEmail() != null
//                && !user.getEmail().equalsIgnoreCase(dto.getEmail());
//
//        // Prevent taking a verified user's email
//        if (emailChanged) {
//            userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
//                if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
//                    throw new EmailAlreadyInUseException("Email already in use by another verified account");
//                }
//            });
//        }
//
//        // Update profile basics
//        user.setFirstName(dto.getFirstName());
//        user.setLastName(dto.getLastName());
//        // IMPORTANT: Do NOT flip user.setVerified(false) here
//
//        String responseMessage = "Profile updated successfully";
//
//        if (emailChanged) {
//            // UPSERT token row (avoid unique-constraint on user_id)
//            String token = UUID.randomUUID().toString();
//
//            VerificationToken vt = verificationTokenRepo.findByUser(user).orElseGet(() -> {
//                VerificationToken t = new VerificationToken();
//                t.setUser(user);
//                return t;
//            });
//
//            vt.setToken(token);
//            vt.setNewEmail(dto.getEmail());
//            vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//            verificationTokenRepo.save(vt);
//
//            boolean emailSendFailed = false;
//            try {
//                emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
//            } catch (Exception e) {
//                logger.error("Failed to send verification email", e);
//                emailSendFailed = true;
//            }
//
//            responseMessage += emailSendFailed
//                    ? " (Failed to send verification email. Please try resending.)"
//                    : " (Verification email sent to new address)";
//        }
//
//        User updatedUser = userRepo.save(user);
//        return ResponseBuilder.build(HttpStatus.OK, responseMessage, toDto(updatedUser));
//    }
//
//
//    public ResponseEntity<SuccessResponse> resendEmailChangeVerification(User user) {
//        VerificationToken existing = verificationTokenRepo.findByUser(user).orElse(null);
//        if (existing == null || existing.getNewEmail() == null || existing.getNewEmail().isBlank()) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No pending email change to verify", null);
//        }
//
//        long secondsLeft = Duration.between(LocalDateTime.now(), existing.getExpiryDate()).getSeconds();
//        if (secondsLeft > 60) {
//            return ResponseBuilder.build(
//                HttpStatus.TOO_MANY_REQUESTS,
//                "Please wait before requesting another verification email",
//                null
//            );
//        }
//
//        String token = UUID.randomUUID().toString();
//        existing.setToken(token);
//        existing.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//        verificationTokenRepo.save(existing);
//
//        try {
//            emailService.sendEmailChangeVerification(existing.getNewEmail(), token, user.getRoles());
//        } catch (Exception e) {
//            logger.error("Failed to resend verification email", e);
//            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to resend verification email", null);
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Verification email resent", null);
//    }
//
//    @Override
//    public ResponseEntity<?> changeUserPassword(User user, ChangePasswordDTO dto) {
//        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
//            ErrorResponse error = new ErrorResponse(
//                HttpStatus.BAD_REQUEST.value(),
//                HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                "Incorrect current password"
//            );
//            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//
//        // Prevent reusing the same password
//        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
//            ErrorResponse error = new ErrorResponse(
//                HttpStatus.BAD_REQUEST.value(),
//                HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                "New password must be different from the current password"
//            );
//            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//
//        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
//        userRepo.save(user);
//        return ResponseBuilder.build(HttpStatus.OK, "Password changed successfully", null);
//    }
//}

//============================================

//package com.rental.serviceimpl;
//
//import java.time.Duration;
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
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormFieldDto;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.ErrorResponse;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.dto.UserProfileDto;
//import com.rental.entity.AboutUs;
//import com.rental.entity.ContactFormField;
//import com.rental.entity.ContactFormSubmission;
//import com.rental.entity.ContactUs;
//import com.rental.entity.User;
//import com.rental.entity.VerificationToken;
//import com.rental.globalexception.EmailAlreadyInUseException;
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
//    @Autowired
//    private PasswordEncoder passwordEncoder;
//
//    @Override
//    public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
//        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());
//
//        ContactFormSubmission submission = new ContactFormSubmission();
//        submission.setFirstName(contactFormSubmissionDto.getFirstName());
//        submission.setLastName(contactFormSubmissionDto.getLastName());
//        submission.setEmail(contactFormSubmissionDto.getEmail());
//        submission.setSubject(contactFormSubmissionDto.getSubject());
//        submission.setMessage(contactFormSubmissionDto.getMessage());
//
//        ContactFormSubmission savedSubmission = contactFormSubmissionRepo.save(submission);
//        logger.info("Contact form submission saved to database with ID: {}", savedSubmission.getId());
//
//        String fullname = contactFormSubmissionDto.getFirstName() + " " + contactFormSubmissionDto.getLastName();
//
//        emailService.sendContactFormSubmissionToSupport(
//            fullname,
//            contactFormSubmissionDto.getEmail(),
//            contactFormSubmissionDto.getSubject(),
//            contactFormSubmissionDto.getMessage()
//        );
//        logger.info("Contact form submission email sent to support for user: {}", fullname);
//
//        return ResponseBuilder.build(HttpStatus.CREATED, "Form submitted successfully", savedSubmission);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getContactUs() {
//        logger.info("Fetching all Contact Us entries");
//
//        List<ContactUs> contactUsList = contactUsRepo.findAll();
//        logger.info("Found {} Contact Us entries", contactUsList.size());
//
//        List<ContactUsDto> contactUsDtos = new ArrayList<>();
//
//        for (ContactUs contactUs : contactUsList) {
//            ContactUsDto dto = new ContactUsDto();
//            dto.setId(contactUs.getId());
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
//        return ResponseBuilder.build(HttpStatus.OK, "Contact Us data fetched successfully", contactUsDtos);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAboutUs() {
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
//        return ResponseBuilder.build(HttpStatus.OK, "About Us data fetched successfully", listAboutUsDtos);
//    }
//
//    private UserProfileDto toDto(User u) {
//        return new UserProfileDto(
//            u.getId(),
//            u.getFirstName(),
//            u.getLastName(),
//            u.getEmail(),
//            u.isVerified(),
//            u.getRoles()
//        );
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUser(Long id) {
//        User user = userRepo.findById(id)
//            .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", toDto(user));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUserByEmail(String email) {
//        User user = userRepo.findByEmail(email)
//            .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", toDto(user));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
//        User user = userRepo.findById(id)
//            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//
//        boolean emailChanged = dto.getEmail() != null && !user.getEmail().equalsIgnoreCase(dto.getEmail());
//
//        if (emailChanged) {
//            userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
//                if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
//                    throw new EmailAlreadyInUseException("Email already in use by another verified account");
//                }
//            });
//        }
//
//        user.setFirstName(dto.getFirstName());
//        user.setLastName(dto.getLastName());
//
//        boolean emailSendFailed = false;
//
//        if (emailChanged) {
//            user.setVerified(false);
//            verificationTokenRepo.deleteAllByUser(user);
//
//            String token = UUID.randomUUID().toString();
//            VerificationToken vt = new VerificationToken();
//            vt.setUser(user);
//            vt.setToken(token);
//            vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//            vt.setNewEmail(dto.getEmail());
//            verificationTokenRepo.save(vt);
//
//            try {
//                emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
//            } catch (Exception e) {
//                logger.error("Failed to send verification email", e);
//                emailSendFailed = true;
//            }
//        }
//
//        User updatedUser = userRepo.save(user);
//
//        String responseMessage = "Profile updated successfully";
//        if (emailChanged) {
//            responseMessage += emailSendFailed
//                ? " (Failed to send verification email. Please try resending.)"
//                : " (Verification email sent to new address)";
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, responseMessage, toDto(updatedUser));
//    }
//
//    // Optional: resend email-change verification with basic throttling
//    public ResponseEntity<SuccessResponse> resendEmailChangeVerification(User user) {
//        VerificationToken existing = verificationTokenRepo.findByUser(user).orElse(null);
//        if (existing == null || existing.getNewEmail() == null) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No pending email change to verify", null);
//        }
//
//        // Throttle: if current token still has >60s left, ask user to wait
//        long secondsLeft = Duration.between(LocalDateTime.now(), existing.getExpiryDate()).getSeconds();
//        if (secondsLeft > 60) {
//            return ResponseBuilder.build(
//                HttpStatus.TOO_MANY_REQUESTS,
//                "Please wait before requesting another verification email",
//                null
//            );
//        }
//
//        verificationTokenRepo.delete(existing);
//
//        String token = UUID.randomUUID().toString();
//        VerificationToken vt = new VerificationToken();
//        vt.setUser(user);
//        vt.setToken(token);
//        vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//        vt.setNewEmail(existing.getNewEmail());
//        verificationTokenRepo.save(vt);
//
//        try {
//            emailService.sendEmailChangeVerification(existing.getNewEmail(), token, user.getRoles());
//        } catch (Exception e) {
//            logger.error("Failed to resend verification email", e);
//            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to resend verification email", null);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Verification email resent", null);
//    }
//
//    @Override
//    public ResponseEntity<?> changeUserPassword(User user, ChangePasswordDTO dto) {
//        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
//            ErrorResponse error = new ErrorResponse(
//                HttpStatus.BAD_REQUEST.value(),
//                HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                "Incorrect current password"
//            );
//            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
//            ErrorResponse error = new ErrorResponse(
//                HttpStatus.BAD_REQUEST.value(),
//                HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                "New password must be different from the current password"
//            );
//            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//
//        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
//        userRepo.save(user);
//        return ResponseBuilder.build(HttpStatus.OK, "Password changed successfully", null);
//    }
//}

//====================================================
//
//package com.rental.serviceimpl;
//
//import java.time.LocalDateTime;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.UUID;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.stereotype.Service;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormFieldDto;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.ErrorResponse;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.dto.UserProfileDto;
//import com.rental.entity.AboutUs;
//import com.rental.entity.ContactFormField;
//import com.rental.entity.ContactFormSubmission;
//import com.rental.entity.ContactUs;
//import com.rental.entity.User;
//import com.rental.entity.VerificationToken;
//import com.rental.globalexception.EmailAlreadyInUseException;
//import com.rental.repository.AboutUsRepository;
//import com.rental.repository.ContactFormSubmissionRepository;
//import com.rental.repository.ContactUsRepository;
//import com.rental.repository.UserRepository;
//import com.rental.repository.VerificationTokenRepository;
//import com.rental.service.EmailService;
//import com.rental.service.UserService;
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
//    @Override
//    public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
//        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());
//
//        ContactFormSubmission submission = new ContactFormSubmission();
//        submission.setFirstName(contactFormSubmissionDto.getFirstName());
//        submission.setLastName(contactFormSubmissionDto.getLastName());
//        submission.setEmail(contactFormSubmissionDto.getEmail());
//        submission.setSubject(contactFormSubmissionDto.getSubject());
//        submission.setMessage(contactFormSubmissionDto.getMessage());
//
//        ContactFormSubmission savedSubmission = contactFormSubmissionRepo.save(submission);
//        logger.info("Contact form submission saved to database with ID: {}", savedSubmission.getId());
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
//        return ResponseBuilder.build(HttpStatus.CREATED, "Form submitted successfully", savedSubmission);
//    }
//
//
//    @Override
//    public ResponseEntity<SuccessResponse> getContactUs() {
//        logger.info("Fetching all Contact Us entries");
//
//        List<ContactUs> contactUsList = contactUsRepo.findAll();
//        logger.info("Found {} Contact Us entries", contactUsList.size());
//
//        List<ContactUsDto> contactUsDtos = new ArrayList<>();
//
//        for (ContactUs contactUs : contactUsList) {
//            ContactUsDto dto = new ContactUsDto();
//            dto.setId(contactUs.getId());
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
//        return ResponseBuilder.build(HttpStatus.OK, "Contact Us data fetched successfully", contactUsDtos);
//    }
//
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAboutUs() {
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
//        return ResponseBuilder.build(HttpStatus.OK, "About Us data fetched successfully", listAboutUsDtos);
//    }
//
////    @Override
////    public ResponseEntity<SuccessResponse> getUser(Long id) {
////        User user = userRepo.findById(id)
////                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));
////
////        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", user);
////    }
////
////    @Override
////    public ResponseEntity<SuccessResponse> getUserByEmail(String email) {
////        User user = userRepo.findByEmail(email)
////                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));
////
////        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", user);
////    }
//    
//
//    private UserProfileDto toDto(User u) {
//        return new UserProfileDto(
//            u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.isVerified(), u.getRoles()
//        );
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUser(Long id) {
//        User user = userRepo.findById(id)
//                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", toDto(user));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUserByEmail(String email) {
//        User user = userRepo.findByEmail(email)
//                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));
//        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", toDto(user));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
//        User user = userRepo.findById(id)
//                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//
//        boolean emailChanged = dto.getEmail() != null && !user.getEmail().equalsIgnoreCase(dto.getEmail());
//
//        if (emailChanged) {
//            userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
//                if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
//                    throw new EmailAlreadyInUseException("Email already in use by another verified account");
//                }
//            });
//        }
//
//        user.setFirstName(dto.getFirstName());
//        user.setLastName(dto.getLastName());
//
//        if (emailChanged) {
//            user.setVerified(false);
//            verificationTokenRepo.deleteAllByUser(user);
//
//            String token = UUID.randomUUID().toString();
//            VerificationToken vt = new VerificationToken();
//            vt.setUser(user);
//            vt.setToken(token);
//            vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//            vt.setNewEmail(dto.getEmail());
//            verificationTokenRepo.save(vt);
//
//            try {
//                emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
//            } catch (Exception e) {
//                logger.error("Failed to send verification email", e);
//            }
//        }
//
//        User updatedUser = userRepo.save(user);
//        String responseMessage = "Profile updated successfully" + (emailChanged ? " (Verification email sent to new address)" : "");
//        return ResponseBuilder.build(HttpStatus.OK, responseMessage, toDto(updatedUser));
//    }
//
//    public ResponseEntity<SuccessResponse> resendEmailChangeVerification(User user) {
//        // Find last token for this user (assuming repo has findByUser)
//        VerificationToken existing = verificationTokenRepo.findByUser(user).orElse(null);
//        if (existing == null || existing.getNewEmail() == null) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No pending email change to verify", null);
//        }
//        verificationTokenRepo.delete(existing);
//
//        String token = UUID.randomUUID().toString();
//        VerificationToken vt = new VerificationToken();
//        vt.setUser(user);
//        vt.setToken(token);
//        vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
//        vt.setNewEmail(existing.getNewEmail());
//        verificationTokenRepo.save(vt);
//
//        try {
//            emailService.sendEmailChangeVerification(existing.getNewEmail(), token, user.getRoles());
//        } catch (Exception e) {
//            logger.error("Failed to resend verification email", e);
//            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to resend verification email", null);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Verification email resent", null);
//    }
//    
////    @Override
////    @Transactional
////    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
////        User user = userRepo.findById(id)
////                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
////
////        boolean emailChanged = dto.getEmail() != null && !user.getEmail().equalsIgnoreCase(dto.getEmail());
////
////
////        if (emailChanged) {
////            userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
////                if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
////                    throw new EmailAlreadyInUseException("Email already in use by another verified account");
////                }
////            });
////        }
////
////        user.setFirstName(dto.getFirstName());
////        user.setLastName(dto.getLastName());
////        if (emailChanged) {
////            user.setVerified(false);
////            verificationTokenRepo.deleteAllByUser(user);
////
////            String token = UUID.randomUUID().toString();
////            VerificationToken vt = new VerificationToken();
////            vt.setUser(user);
////            vt.setToken(token);
////            vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
////            vt.setNewEmail(dto.getEmail());
////
////            verificationTokenRepo.save(vt);
////
////            try {
////                emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
////            } catch (Exception e) {
////                logger.error("Failed to send verification email", e);
////                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Profile updated, but failed to send verification email", null);
////            }
////        }
////
////        User updatedUser = userRepo.save(user);
////
////        String responseMessage = "Profile updated successfully" +
////                (emailChanged ? " (Verification email sent to new address)" : "");
////
////        return ResponseBuilder.build(HttpStatus.OK, responseMessage, updatedUser);
////    }
////    
//    
//
//
//    
//    @Override
//    public ResponseEntity<?> changeUserPassword(User user, ChangePasswordDTO dto) {
//        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
//
//        if (!encoder.matches(dto.getOldPassword(), user.getPassword())) {
//            ErrorResponse error = new ErrorResponse(
//                HttpStatus.BAD_REQUEST.value(),
//                HttpStatus.BAD_REQUEST.getReasonPhrase(),
//                "Incorrect current password"
//            );
//            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//        }
//
//        user.setPassword(encoder.encode(dto.getNewPassword()));
//        userRepo.save(user);
//        return ResponseBuilder.build(HttpStatus.OK, "Password changed successfully", null);
//    }
//
//}

//===========================================================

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
import com.rental.dto.ErrorResponse; // Import ErrorResponse
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.AboutUs;
import com.rental.entity.ContactFormField;
import com.rental.entity.ContactFormSubmission;
import com.rental.entity.ContactUs;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.globalexception.EmailAlreadyInUseException;
import com.rental.repository.AboutUsRepository;
import com.rental.repository.ContactFormSubmissionRepository;
import com.rental.repository.ContactUsRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.EmailService;
import com.rental.service.UserService;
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
    public ResponseEntity<SuccessResponse> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());

        ContactFormSubmission submission = new ContactFormSubmission();
        submission.setFirstName(contactFormSubmissionDto.getFirstName());
        submission.setLastName(contactFormSubmissionDto.getLastName());
        submission.setEmail(contactFormSubmissionDto.getEmail());
        submission.setSubject(contactFormSubmissionDto.getSubject());
        submission.setMessage(contactFormSubmissionDto.getMessage());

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

        return ResponseBuilder.build(HttpStatus.CREATED, "Form submitted successfully", savedSubmission);
    }


    @Override
    public ResponseEntity<SuccessResponse> getContactUs() {
        logger.info("Fetching all Contact Us entries");

        List<ContactUs> contactUsList = contactUsRepo.findAll();
        logger.info("Found {} Contact Us entries", contactUsList.size());

        List<ContactUsDto> contactUsDtos = new ArrayList<>();

        for (ContactUs contactUs : contactUsList) {
            ContactUsDto dto = new ContactUsDto();
            dto.setId(contactUs.getId());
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

        return ResponseBuilder.build(HttpStatus.OK, "Contact Us data fetched successfully", contactUsDtos);
    }


    @Override
    public ResponseEntity<SuccessResponse> getAboutUs() {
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

        return ResponseBuilder.build(HttpStatus.OK, "About Us data fetched successfully", listAboutUsDtos);
    }

    @Override
    public ResponseEntity<SuccessResponse> getUser(Long id) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the id: " + id));

        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully", user);
    }

    @Override
    public ResponseEntity<SuccessResponse> getUserByEmail(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with the Email: " + email));

        return ResponseBuilder.build(HttpStatus.OK, "User fetched successfully by email", user);
    }
    /*
        @Override
        @Transactional
        public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
            User user = userRepo.findById(id)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));

            boolean emailChanged = dto.getEmail() != null && !user.getEmail().equalsIgnoreCase(dto.getEmail());


            if (emailChanged) {
                userRepo.findByEmail(dto.getEmail()).ifPresent(existingUser -> {
                    if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
                        throw new EmailAlreadyInUseException("Email already in use by another verified account");
                    }
                });
            }

            user.setFirstName(dto.getFirstName());
            user.setLastName(dto.getLastName());
            if (emailChanged) {
                user.setVerified(false);
                verificationTokenRepo.deleteAllByUser(user);

                String token = UUID.randomUUID().toString();
                VerificationToken vt = new VerificationToken();
                vt.setUser(user);
                vt.setToken(token);
                vt.setExpiryDate(LocalDateTime.now().plusMinutes(10));
                vt.setNewEmail(dto.getEmail());

                verificationTokenRepo.save(vt);

                try {
                    emailService.sendEmailChangeVerification(dto.getEmail(), token, user.getRoles());
                } catch (Exception e) {
                    logger.error("Failed to send verification email", e);
                    return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Profile updated, but failed to send verification email", null);
                }
            }

            User updatedUser = userRepo.save(user);

            String responseMessage = "Profile updated successfully" +
                    (emailChanged ? " (Verification email sent to new address)" : "");

            return ResponseBuilder.build(HttpStatus.OK, responseMessage, updatedUser);
        }
      */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String currentEmail = user.getEmail();
        String newEmail = dto.getEmail();

        // Case-1: Same email or no new email provided – directly update first name and last name
        if (newEmail == null || newEmail.trim().isEmpty() || currentEmail.equalsIgnoreCase(newEmail)) {
            user.setFirstName(dto.getFirstName());
            user.setLastName(dto.getLastName());
            // Save the updated user
            User updatedUser = userRepo.save(user);

            return ResponseBuilder.build(HttpStatus.OK,
                    "Profile updated successfully",
                    new UpdateProfileDTO(updatedUser.getFirstName(), updatedUser.getLastName(), currentEmail)
            );
        }

        // Case-2: Email change requested – don't update yet, just create token
        // if (newEmail != null)
        userRepo.findByEmail(newEmail).ifPresent(existingUser -> {
            if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
                throw new EmailAlreadyInUseException("Email "+newEmail+" already in use by another verified account");
            }
        });

        // Delete old tokens
        verificationTokenRepo.deleteByUserId(id);

        // Create new token with pending updates
        String token = UUID.randomUUID().toString();
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setToken(token);
        vt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        vt.setNewEmail(newEmail);
        vt.setFirstName(dto.getFirstName());
        vt.setLastName(dto.getLastName());

        verificationTokenRepo.save(vt);

        // Send email
        try {
            emailService.sendEmailChangeVerification(newEmail, token, user.getRoles());
        } catch (Exception e) {
            // In case of any exception, deleting the token from the DB, to not cause the 500 Internal server
            // (Database access error),Duplicate entry '5' for key 'verification_tokens.UKdqp95ggn6gvm865km5muba2o5'
            verificationTokenRepo.deleteByUserId(id);
            logger.error("Failed to send verification email to: {}",newEmail, e);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Verification email sending failed",
                    null
            );
        }

        return ResponseBuilder.build(
                HttpStatus.OK,
                "Verification email sent to "+newEmail+".\nYour profile will be updated after verification.",
                null
        );
    }

    @Override
    public ResponseEntity<?> changeUserPassword(User user, ChangePasswordDTO dto) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        if (!encoder.matches(dto.getOldPassword(), user.getPassword())) {
            ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Incorrect current password"
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        user.setPassword(encoder.encode(dto.getNewPassword()));
        userRepo.save(user);
        return ResponseBuilder.build(HttpStatus.OK, "Password changed successfully", null);
    }


}