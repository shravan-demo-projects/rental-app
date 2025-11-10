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
import com.rental.dto.ErrorResponse;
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
            aboutUsDto.setMission(aboutUs.getMission());
            aboutUsDto.setVision(aboutUs.getVision());
            aboutUsDto.setOurStory(aboutUs.getOurStory());
            aboutUsDto.setWhyChoose(aboutUs.getWhyChoose());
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
    
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateUserProfile(Long id, UpdateProfileDTO dto) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String currentEmail = user.getEmail();
        String newEmail = dto.getEmail();

        if (newEmail == null || newEmail.trim().isEmpty() || currentEmail.equalsIgnoreCase(newEmail)) {
            user.setFirstName(dto.getFirstName());
            user.setLastName(dto.getLastName());
            User updatedUser = userRepo.save(user);

            return ResponseBuilder.build(HttpStatus.OK,
                    "Profile updated successfully",
                    new UpdateProfileDTO(updatedUser.getFirstName(), updatedUser.getLastName(), currentEmail)
            );
        }
        userRepo.findByEmail(newEmail).ifPresent(existingUser -> {
            if (!existingUser.getId().equals(user.getId()) && existingUser.isVerified()) {
                throw new EmailAlreadyInUseException("Email "+newEmail+" already in use by another verified account");
            }
        });

        verificationTokenRepo.deleteByUserId(id);

        String token = UUID.randomUUID().toString();
        VerificationToken vt = new VerificationToken();
        vt.setUser(user);
        vt.setToken(token);
        vt.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        vt.setNewEmail(newEmail);
        vt.setFirstName(dto.getFirstName());
        vt.setLastName(dto.getLastName());

        verificationTokenRepo.save(vt);

        try {
            emailService.sendEmailChangeVerification(newEmail, token, user.getRoles());
        } catch (Exception e) {            verificationTokenRepo.deleteByUserId(id);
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