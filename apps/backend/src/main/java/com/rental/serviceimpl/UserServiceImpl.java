package com.rental.serviceimpl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactFormFieldDto;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.AboutUs;
import com.rental.entity.ContactFormField;
import com.rental.entity.ContactFormSubmission;
import com.rental.entity.ContactUs;
import com.rental.entity.User;
import com.rental.repository.AboutUsRepository;
import com.rental.repository.ContactFormSubmissionRepository;
import com.rental.repository.ContactUsRepository;
import com.rental.repository.UserRepository;
import com.rental.service.EmailService;
import com.rental.service.UserService;

import jakarta.validation.Valid;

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
    
    
    
    
    public ResponseEntity<String> contactFormSubmission(ContactFormSubmissionDto contactFormSubmissionDto) {
        logger.info("Received contact form submission from: {} {}", contactFormSubmissionDto.getFirstName(), contactFormSubmissionDto.getLastName());

        ContactFormSubmission submission = new ContactFormSubmission();
        submission.setFirstName(contactFormSubmissionDto.getFirstName());
        submission.setLastName(contactFormSubmissionDto.getLastName());
        submission.setEmail(contactFormSubmissionDto.getEmail());
        submission.setPhone(contactFormSubmissionDto.getPhone());
        submission.setSubject(contactFormSubmissionDto.getSubject());
        submission.setMessage(contactFormSubmissionDto.getMessage());

        contactFormSubmissionRepo.save(submission);
        logger.info("Contact form submission saved to database.");

        String fullname = contactFormSubmissionDto.getFirstName() + " " + contactFormSubmissionDto.getLastName();

        emailService.sendContactFormSubmissionToSupport(
                fullname,
                contactFormSubmissionDto.getEmail(),
                contactFormSubmissionDto.getPhone(),
                contactFormSubmissionDto.getSubject(),
                contactFormSubmissionDto.getMessage()
            );
        logger.info("Contact form submission email sent to support for user: {}", fullname);

        return new ResponseEntity<>("Form submitted successfully", HttpStatus.CREATED);
    }


    public ResponseEntity<List<ContactUsDto>> getContactUs() {
        logger.info("Fetching all Contact Us entries");

        List<ContactUs> contactUsList = contactUsRepo.findAll();
        logger.info("Found {} Contact Us entries", contactUsList.size());

        List<ContactUsDto> contactUsDtos = new ArrayList<>();

        for (ContactUs contactUs : contactUsList) {
            ContactUsDto dto = new ContactUsDto();
            dto.setTitle(contactUs.getTitle());
            dto.setSubtitle(contactUs.getSubtitle()); 
            dto.setEmail(contactUs.getEmail());
            dto.setPhone(contactUs.getPhone());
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

        return new ResponseEntity<>(contactUsDtos, HttpStatus.OK);
    }


    public ResponseEntity<List<AboutUsDto>> getAboutUs() {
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

        return new ResponseEntity<>(listAboutUsDtos, HttpStatus.OK);
    }


	public ResponseEntity<User> getUser(Long id) {
		
		User user=userRepo.findById(id).orElseThrow(()-> new UsernameNotFoundException("User Not Found with the id"));
		
		return new ResponseEntity<User>(user,HttpStatus.OK);
	}


	public ResponseEntity<User> getUserByEmail(String email) {
		
        User user=userRepo.findByEmail(email).orElseThrow(()-> new UsernameNotFoundException("User Not Found with the Email"));
		
	    return new ResponseEntity<User>(user,HttpStatus.OK);
		
	}




	
}

