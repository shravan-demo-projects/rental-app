//package com.rental.serviceimpl;

//
//import java.io.IOException;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Optional;
//import java.util.stream.Collectors;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.web.multipart.MultipartFile;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ContactFormFieldDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.entity.AboutUs;
//import com.rental.entity.ContactFormField;
//import com.rental.entity.ContactUs;
//import com.rental.repository.AboutUsRepository;
//import com.rental.repository.ContactUsRepository;
//import com.rental.service.AdminService;
//
//import jakarta.transaction.Transactional;
//
//@Service
//public class AdminServiceImpl implements AdminService {
//
//    private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);
//
//    @Autowired
//    private ContactUsRepository contactUsRepo;
//
//    @Autowired
//    private AboutUsRepository aboutUsRepo;
//    
//    @Autowired
//    private S3Service s3Service; 
//
//    @Override
//    public ResponseEntity<String> createContactUs(ContactUsDto contactUsDto) {
//        logger.info("Attempting to create Contact Us");
//
//        if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
//            logger.warn("Contact Us already exists. Cannot create another one.");
//            return new ResponseEntity<>("Contact Us already exists", HttpStatus.CONFLICT);
//        }
//
//        ContactUs contactUs = new ContactUs();
//        contactUs.setTitle(contactUsDto.getTitle());
//        contactUs.setSubtitle(contactUsDto.getSubtitle());
//        contactUs.setEmail(contactUsDto.getEmail());
//        contactUs.setAddress(contactUsDto.getAddress());
//
//        List<ContactFormField> fields = contactUsDto.getFormFields().stream().map(fieldDto -> {
//            ContactFormField field = new ContactFormField();
//            field.setLabel(fieldDto.getLabel());
//            field.setFieldName(fieldDto.getFieldName());
//            field.setInputType(fieldDto.getInputType());
//            field.setRequired(fieldDto.isRequired());
//            field.setDisplayOrder(fieldDto.getDisplayOrder());
//            field.setContactUs(contactUs);
//            return field;
//        }).collect(Collectors.toList());
//
//        contactUs.setFormFields(fields);
//
//        contactUsRepo.save(contactUs);
//        logger.info("Contact Us successfully created");
//
//        return new ResponseEntity<>("Successfully Created Contact Us", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<String> updateContactUs(ContactUsDto contactUsDto) {
//        logger.info("Attempting to update Contact Us");
//
//        Optional<ContactUs> optionalContactUs = contactUsRepo.findTopByOrderByIdDesc();
//
//        if (optionalContactUs.isEmpty()) {
//            logger.warn("No existing Contact Us found to update");
//            return new ResponseEntity<>("No Contact Us entry found to update", HttpStatus.NOT_FOUND);
//        }
//
//        ContactUs contactUs = optionalContactUs.get();
//
//        contactUs.setTitle(contactUsDto.getTitle());
//        contactUs.setSubtitle(contactUsDto.getSubtitle());
//        contactUs.setEmail(contactUsDto.getEmail());
//        contactUs.setAddress(contactUsDto.getAddress());
//
//        contactUs.getFormFields().clear();  
//
//        List<ContactFormField> newFields = contactUsDto.getFormFields().stream().map(fieldDto -> {
//            ContactFormField field = new ContactFormField();
//            field.setLabel(fieldDto.getLabel());
//            field.setFieldName(fieldDto.getFieldName());
//            field.setInputType(fieldDto.getInputType());
//            field.setRequired(fieldDto.isRequired());
//            field.setDisplayOrder(fieldDto.getDisplayOrder());
//            field.setContactUs(contactUs);
//            return field;
//        }).collect(Collectors.toList());
//
//        contactUs.getFormFields().addAll(newFields);
//
//        contactUsRepo.save(contactUs);
//        logger.info("Contact Us successfully updated");
//
//        return new ResponseEntity<>("Successfully Updated Contact Us", HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<List<ContactUsDto>> getAllContactUs() {
//        List<ContactUs> contactUsList = contactUsRepo.findAll();
//        List<ContactUsDto> contactUsDtoList = new ArrayList<>();
//
//        for (ContactUs contactUs : contactUsList) {
//            ContactUsDto dto = new ContactUsDto();
//            dto.setId(contactUs.getId());
//            dto.setTitle(contactUs.getTitle());
//            dto.setSubtitle(contactUs.getSubtitle());
//            dto.setEmail(contactUs.getEmail());
//            dto.setAddress(contactUs.getAddress());
//            
//           List<ContactFormField> listContactFormFields = contactUs.getFormFields();
//           
//           List<ContactFormFieldDto> listContactFormFieldDtos=new ArrayList<>();
//           
//           for(ContactFormField contactFormField:listContactFormFields) {
//        	   
//        	   ContactFormFieldDto contactFormFieldDto=new ContactFormFieldDto();
//        	   contactFormFieldDto.setId(contactFormField.getId());
//        	   contactFormFieldDto.setLabel(contactFormField.getLabel());
//        	   contactFormFieldDto.setFieldName(contactFormField.getFieldName());
//        	   contactFormFieldDto.setInputType(contactFormField.getInputType());
//        	   contactFormFieldDto.setDisplayOrder(contactFormField.getDisplayOrder());
//        	   contactFormFieldDto.setRequired(contactFormField.isRequired());
//        	   listContactFormFieldDtos.add(contactFormFieldDto);
//        	   
//           }
//           dto.setFormFields(listContactFormFieldDtos);
//           
//           contactUsDtoList.add(dto);
//        }   
//           return new ResponseEntity<List<ContactUsDto>>(contactUsDtoList,HttpStatus.OK);
//    }
//
//    
//    @Override
//    public ResponseEntity<String> deleteContactFormField(Long contactUsId, Long fieldId) {
//        logger.info("Attempting to delete form field with id {} from Contact Us with id {}", fieldId, contactUsId);
//
//        Optional<ContactUs> optionalContactUs = contactUsRepo.findById(contactUsId);
//
//        if (optionalContactUs.isEmpty()) {
//            logger.warn("Contact Us with id {} not found", contactUsId);
//            return new ResponseEntity<>("ContactUs entry not found", HttpStatus.NOT_FOUND);
//        }
//
//        ContactUs contactUs = optionalContactUs.get();
//
//        boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));
//
//        if (!removed) {
//            logger.warn("Form field with id {} not found in Contact Us with id {}", fieldId, contactUsId);
//            return new ResponseEntity<>("Form field not found", HttpStatus.NOT_FOUND);
//        }
//
//        contactUsRepo.save(contactUs);
//        logger.info("Form field with id {} deleted successfully from Contact Us with id {}", fieldId, contactUsId);
//
//        return new ResponseEntity<>("Form field deleted successfully", HttpStatus.OK);
//    }
//    
//    @Override
//    @Transactional
//    public ResponseEntity<String> createAboutUs(AboutUsDto dto, MultipartFile file) {
//
//    	 logger.info("Attempting to create About Us");
//
//         if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
//             logger.warn("About Us already exists. Cannot create another one.");
//             return new ResponseEntity<>("About Us already exists", HttpStatus.CONFLICT);
//         }
//
//        AboutUs aboutUs = new AboutUs();
//
//        aboutUs.setTitle(dto.getTitle());
//        aboutUs.setDescription(dto.getDescription());
//
//        if (file != null && !file.isEmpty()) {
//            String originalFilename = file.getOriginalFilename();
//            String extension = getFileExtension(originalFilename).toLowerCase();
//            if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
//                return ResponseEntity.badRequest().body("Invalid file format: " + extension);
//            }
//            try {
//                String imageUrl = s3Service.uploadFile(file, "about-us-images");
//                aboutUs.setImage(imageUrl);
//            } catch (IOException e) {
//                logger.error("Error uploading image", e);
//                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                        .body("File upload error: " + e.getMessage());
//            }
//        }
//
//        aboutUs.setOurMission(dto.getOurMission());
//        aboutUs.setOurVision(dto.getOurVision());
//        aboutUs.setOurStory(dto.getOurStory());
//
//        aboutUsRepo.save(aboutUs);
//        logger.info("AboutUs added with image.");
//        return ResponseEntity.status(HttpStatus.CREATED).body("AboutUs added successfully.");
//    }
//
//    private String getFileExtension(String filename) {
//        return filename.substring(filename.lastIndexOf('.') + 1);
//    }
//
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> updateAboutUs(AboutUsDto dto, MultipartFile file) {
//
//    	 logger.info("Attempting to update About Us");
//
//         Optional<AboutUs> optionalAboutUs = aboutUsRepo.findTopByOrderByIdDesc();
//
//         if (optionalAboutUs.isEmpty()) {
//             logger.warn("No existing About Us found to update");
//             return new ResponseEntity<>("No About Us entry found to update", HttpStatus.NOT_FOUND);
//         }
//
//        AboutUs aboutUs = optionalAboutUs.get();
//
//        aboutUs.setTitle(dto.getTitle());
//        aboutUs.setDescription(dto.getDescription());
//
//        if (file != null && !file.isEmpty()) {
//            String originalFilename = file.getOriginalFilename();
//            String extension = getFileExtension(originalFilename).toLowerCase();
//            if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
//                return ResponseEntity.badRequest().body("Invalid file format: " + extension);
//            }
//
//            try {
//                if (aboutUs.getImage() != null && !aboutUs.getImage().isEmpty()) {
//                    s3Service.deleteFile(aboutUs.getImage());
//                }
//                String imageUrl = s3Service.uploadFile(file, "about-us-images");
//                aboutUs.setImage(imageUrl);
//            } catch (IOException e) {
//                logger.error("Error updating image", e);
//                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                        .body("File upload error: " + e.getMessage());
//            }
//        }
//        aboutUs.setOurMission(dto.getOurMission());
//        aboutUs.setOurVision(dto.getOurVision());
//        aboutUs.setOurStory(dto.getOurStory());
//
//        aboutUsRepo.save(aboutUs);
//        logger.info("AboutUs updated with image.");
//        return ResponseEntity.ok("AboutUs updated successfully.");
//    }
//
//    @Override
//    public ResponseEntity<List<AboutUsDto>> getAllAboutUs() {
//        List<AboutUs> aboutUsList = aboutUsRepo.findAll();
//        List<AboutUsDto> aboutUsDtoList = new ArrayList<>();
//
//        for (AboutUs aboutUs : aboutUsList) {
//            AboutUsDto dto = new AboutUsDto();
//            dto.setId(aboutUs.getId());
//            dto.setTitle(aboutUs.getTitle());
//            dto.setDescription(aboutUs.getDescription());
//            dto.setImage(aboutUs.getImage());
//            dto.setOurMission(aboutUs.getOurMission());
//            dto.setOurVision(aboutUs.getOurVision());
//            dto.setOurStory(aboutUs.getOurStory());
//
//            aboutUsDtoList.add(dto);
//        }
//        return ResponseEntity.ok(aboutUsDtoList);
//    }
// 
//}
//



package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.repository.*;
import com.rental.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);

    @Autowired
    private ContactUsRepository contactUsRepo;
    
    @Autowired
    private AboutUsRepository aboutUsRepo;
    
    @Autowired
    private S3Service s3Service;

    @Override
    public ResponseEntity<SuccessResponse> createContactUs(ContactUsDto contactUsDto, HttpServletRequest request) {
        if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
            return ResponseBuilder.build(HttpStatus.CONFLICT, "Contact Us already exists", null, request);
        }

        ContactUs contactUs = new ContactUs();
        contactUs.setTitle(contactUsDto.getTitle());
        contactUs.setSubtitle(contactUsDto.getSubtitle());
        contactUs.setEmail(contactUsDto.getEmail());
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

        ContactUs saved = contactUsRepo.save(contactUs);
        ContactUsDto responseDto = mapToContactUsDto(saved);

        return ResponseBuilder.build(HttpStatus.CREATED, "Successfully Created Contact Us", responseDto, request);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateContactUs(ContactUsDto contactUsDto, HttpServletRequest request) {
        Optional<ContactUs> optional = contactUsRepo.findTopByOrderByIdDesc();
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No Contact Us entry found", null, request);
        }

        ContactUs contactUs = optional.get();
        contactUs.setTitle(contactUsDto.getTitle());
        contactUs.setSubtitle(contactUsDto.getSubtitle());
        contactUs.setEmail(contactUsDto.getEmail());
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

        ContactUsDto responseDto = mapToContactUsDto(contactUs);
        return ResponseBuilder.build(HttpStatus.OK, "Successfully Updated Contact Us", responseDto, request);
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteContactFormField(Long contactUsId, Long fieldId, HttpServletRequest request) {
        Optional<ContactUs> optional = contactUsRepo.findById(contactUsId);
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "ContactUs entry not found", null, request);
        }

        ContactUs contactUs = optional.get();
        boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));

        if (!removed) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Form field not found", null, request);
        }

        contactUsRepo.save(contactUs);
        return ResponseBuilder.build(HttpStatus.OK, "Form field deleted successfully", null, request);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> createAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request) {
        if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
            return ResponseBuilder.build(HttpStatus.CONFLICT, "About Us already exists", null, request);
        }

        AboutUs aboutUs = new AboutUs();
        aboutUs.setTitle(dto.getTitle());
        aboutUs.setDescription(dto.getDescription());

        if (file != null && !file.isEmpty()) {
            String extension = getFileExtension(file.getOriginalFilename());
            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid file format", null, request);
            }
            try {
                String imageUrl = s3Service.uploadFile(file, "about-us-images");
                aboutUs.setImage(imageUrl);
            } catch (IOException e) {
                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "File upload error", null, request);
            }
        }

        aboutUs.setOurMission(dto.getOurMission());
        aboutUs.setOurVision(dto.getOurVision());
        aboutUs.setOurStory(dto.getOurStory());

        AboutUs saved = aboutUsRepo.save(aboutUs);
        return ResponseBuilder.build(HttpStatus.CREATED, "AboutUs added successfully", saved, request);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request) {
        Optional<AboutUs> optional = aboutUsRepo.findTopByOrderByIdDesc();
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No About Us entry found", null, request);
        }

        AboutUs aboutUs = optional.get();
        aboutUs.setTitle(dto.getTitle());
        aboutUs.setDescription(dto.getDescription());

        if (file != null && !file.isEmpty()) {
            String extension = getFileExtension(file.getOriginalFilename());
            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid file format", null, request);
            }
            try {
                if (aboutUs.getImage() != null) s3Service.deleteFile(aboutUs.getImage());
                String imageUrl = s3Service.uploadFile(file, "about-us-images");
                aboutUs.setImage(imageUrl);
            } catch (IOException e) {
                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "File upload error", null, request);
            }
        }

        aboutUs.setOurMission(dto.getOurMission());
        aboutUs.setOurVision(dto.getOurVision());
        aboutUs.setOurStory(dto.getOurStory());

        aboutUsRepo.save(aboutUs);
        return ResponseBuilder.build(HttpStatus.OK, "AboutUs updated successfully", aboutUs, request);
    }

    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private ContactUsDto mapToContactUsDto(ContactUs contactUs) {
        ContactUsDto dto = new ContactUsDto();
        dto.setId(contactUs.getId());
        dto.setTitle(contactUs.getTitle());
        dto.setSubtitle(contactUs.getSubtitle());
        dto.setEmail(contactUs.getEmail());
        dto.setAddress(contactUs.getAddress());
        List<ContactFormFieldDto> fieldDtos = contactUs.getFormFields().stream().map(field -> {
            ContactFormFieldDto fd = new ContactFormFieldDto();
            fd.setId(field.getId());
            fd.setLabel(field.getLabel());
            fd.setFieldName(field.getFieldName());
            fd.setInputType(field.getInputType());
            fd.setRequired(field.isRequired());
            fd.setDisplayOrder(field.getDisplayOrder());
            return fd;
        }).collect(Collectors.toList());
        dto.setFormFields(fieldDtos);
        return dto;
    }
}
