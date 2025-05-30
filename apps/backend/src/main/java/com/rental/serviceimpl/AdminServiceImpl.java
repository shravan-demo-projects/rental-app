package com.rental.serviceimpl;
 
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
 
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
 
import com.rental.dto.AboutUsDto;
import com.rental.dto.ContactUsDto;
import com.rental.entity.AboutUs;
import com.rental.entity.ContactFormField;
import com.rental.entity.ContactUs;
import com.rental.repository.AboutUsRepository;
import com.rental.repository.ContactUsRepository;
import com.rental.service.AdminService;
 
@Service
public class AdminServiceImpl implements AdminService {
 
    private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);
 
    @Autowired
    private ContactUsRepository contactUsRepo;
 
    @Autowired
    private AboutUsRepository aboutUsRepo;
 
    public ResponseEntity<String> createContactUs(ContactUsDto contactUsDto) {
        logger.info("Attempting to create Contact Us");
 
        if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
            logger.warn("Contact Us already exists. Cannot create another one.");
            return new ResponseEntity<>("Contact Us already exists", HttpStatus.CONFLICT);
        }
 
        ContactUs contactUs = new ContactUs();
        contactUs.setTitle(contactUsDto.getTitle());
        contactUs.setSubtitle(contactUsDto.getSubtitle());
        contactUs.setEmail(contactUsDto.getEmail());
        contactUs.setPhone(contactUsDto.getPhone());
        contactUs.setAddress(contactUsDto.getAddress());
 
        List<ContactFormField> fields = contactUsDto.getFormFields().stream().map(fieldDto -> {
            ContactFormField field = new ContactFormField();
            field.setLabel(fieldDto.getLabel());
            field.setFieldName(fieldDto.getFieldName());
            field.setInputType(fieldDto.getInputType());
            field.setRequired(fieldDto.isRequired());
            field.setDisplayOrder(fieldDto.getDisplayOrder());
            field.setContactUs(contactUs);
            return field;
        }).collect(Collectors.toList());
 
        contactUs.setFormFields(fields);
 
        contactUsRepo.save(contactUs);
        logger.info("Contact Us successfully created");
 
        return new ResponseEntity<>("Successfully Created Contact Us", HttpStatus.CREATED);
    }
 
    public ResponseEntity<String> updateContactUs(ContactUsDto contactUsDto) {
        logger.info("Attempting to update Contact Us");
 
        Optional<ContactUs> optionalContactUs = contactUsRepo.findTopByOrderByIdDesc();
 
        if (optionalContactUs.isEmpty()) {
            logger.warn("No existing Contact Us found to update");
            return new ResponseEntity<>("No Contact Us entry found to update", HttpStatus.NOT_FOUND);
        }
 
        ContactUs contactUs = optionalContactUs.get();
 
        contactUs.setTitle(contactUsDto.getTitle());
        contactUs.setSubtitle(contactUsDto.getSubtitle());
        contactUs.setEmail(contactUsDto.getEmail());
        contactUs.setPhone(contactUsDto.getPhone());
        contactUs.setAddress(contactUsDto.getAddress());
 
        contactUs.getFormFields().clear();  
 
        List<ContactFormField> newFields = contactUsDto.getFormFields().stream().map(fieldDto -> {
            ContactFormField field = new ContactFormField();
            field.setLabel(fieldDto.getLabel());
            field.setFieldName(fieldDto.getFieldName());
            field.setInputType(fieldDto.getInputType());
            field.setRequired(fieldDto.isRequired());
            field.setDisplayOrder(fieldDto.getDisplayOrder());
            field.setContactUs(contactUs);
            return field;
        }).collect(Collectors.toList());
 
        contactUs.getFormFields().addAll(newFields);
 
        contactUsRepo.save(contactUs);
        logger.info("Contact Us successfully updated");
 
        return new ResponseEntity<>("Successfully Updated Contact Us", HttpStatus.OK);
    }
 
 
    public ResponseEntity<String> createAboutUs(AboutUsDto aboutUsDto) {
        logger.info("Attempting to create About Us");
 
        if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
            logger.warn("About Us already exists. Cannot create another one.");
            return new ResponseEntity<>("About Us already exists", HttpStatus.CONFLICT);
        }
 
        AboutUs aboutUs = new AboutUs();
        aboutUs.setTitle(aboutUsDto.getTitle());
        aboutUs.setDescription(aboutUsDto.getDescription());
        aboutUs.setImageUrl(aboutUsDto.getImageUrl());
 
        aboutUsRepo.save(aboutUs);
        logger.info("About Us successfully created");
 
        return new ResponseEntity<>("Successfully Created About Us", HttpStatus.CREATED);
    }
 
    public ResponseEntity<String> updateAboutUs(AboutUsDto aboutUsDto) {
        logger.info("Attempting to update About Us");
 
        Optional<AboutUs> optionalAboutUs = aboutUsRepo.findTopByOrderByIdDesc();
 
        if (optionalAboutUs.isEmpty()) {
            logger.warn("No existing About Us found to update");
            return new ResponseEntity<>("No About Us entry found to update", HttpStatus.NOT_FOUND);
        }
 
        AboutUs aboutUs = optionalAboutUs.get();
        aboutUs.setTitle(aboutUsDto.getTitle());
        aboutUs.setDescription(aboutUsDto.getDescription());
        aboutUs.setImageUrl(aboutUsDto.getImageUrl());
 
        aboutUsRepo.save(aboutUs);
        logger.info("About Us successfully updated");
 
        return new ResponseEntity<>("Successfully Updated About Us", HttpStatus.OK);
    }
 
    public ResponseEntity<String> deleteContactFormField(Long contactUsId, Long fieldId) {
        logger.info("Attempting to delete form field with id {} from Contact Us with id {}", fieldId, contactUsId);
 
        Optional<ContactUs> optionalContactUs = contactUsRepo.findById(contactUsId);
 
        if (optionalContactUs.isEmpty()) {
            logger.warn("Contact Us with id {} not found", contactUsId);
            return new ResponseEntity<>("ContactUs entry not found", HttpStatus.NOT_FOUND);
        }
 
        ContactUs contactUs = optionalContactUs.get();
 
        boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));
 
        if (!removed) {
            logger.warn("Form field with id {} not found in Contact Us with id {}", fieldId, contactUsId);
            return new ResponseEntity<>("Form field not found", HttpStatus.NOT_FOUND);
        }
 
        contactUsRepo.save(contactUs);
        logger.info("Form field with id {} deleted successfully from Contact Us with id {}", fieldId, contactUsId);
 
        return new ResponseEntity<>("Form field deleted successfully", HttpStatus.OK);
    }
 
}
 