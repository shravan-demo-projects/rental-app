package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import com.rental.globalexception.*;
import com.rental.entity.AboutUs;
import com.rental.entity.ContactFormField;
import com.rental.entity.ContactUs;
import com.rental.globalexception.*;
import com.rental.repository.*;
import com.rental.service.AdminService;
import com.rental.util.AuditLogger;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);

    @Autowired
    private ContactUsRepository contactUsRepo;
    
    @Autowired
    private AboutUsRepository aboutUsRepo;
    
    @Autowired
    private UserRepository userRepo;
    
    @Autowired
    private S3Service s3Service;
    
    @Autowired
    private AuditLogger auditLogger;

    private User getCurrentUser() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            return userRepo.findByEmail(email).orElse(null);
        } catch (Exception e) {
            logger.warn("Could not retrieve current user: {}", e.getMessage());
            return null;
        }
    }

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional
    public ResponseEntity<?> createContactUs(ContactUsDto contactUsDto, HttpServletRequest request) {
        User currentUser = getCurrentUser();
        
        try {
            // Check if Contact Us already exists
            if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
                auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_CREATED, AuditStatus.DENIED, 
                        "Contact Us creation failed: already exists", request);
                throw new ContactUsAlreadyExistsException("Contact Us already exists");
            }

            // Create Contact Us entity
            ContactUs contactUs = new ContactUs();
            contactUs.setTitle(contactUsDto.getTitle());
            contactUs.setSubtitle(contactUsDto.getSubtitle());
            contactUs.setEmail(contactUsDto.getEmail());
            contactUs.setAddress(contactUsDto.getAddress());

            // Map form fields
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

            // Audit successful creation
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_CREATED, AuditStatus.SUCCESS, 
                    String.format("Contact Us created with %d form fields", fields.size()), request);

            ContactUsDto responseDto = mapToContactUsDto(saved);
            return ResponseBuilder.build(HttpStatus.CREATED, "Successfully Created Contact Us", responseDto);

        } catch (ContactUsAlreadyExistsException e) {
            throw e; // Re-throw with audit already logged
        } catch (Exception e) {
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_CREATED, AuditStatus.DENIED, 
                    "Contact Us creation failed: " + e.getMessage(), request);
            logger.error("Contact Us creation failed for user {}: {}", 
                    currentUser != null ? currentUser.getEmail() : "unknown", e.getMessage(), e);
            throw new RuntimeException("Failed to create Contact Us", e);
        }
    }
    
    @Override
    @Transactional
    public ResponseEntity<?> updateContactUs(ContactUsDto contactUsDto, HttpServletRequest request) {
        User currentUser = getCurrentUser();
        
        try {
            ContactUs contactUs = contactUsRepo.findTopByOrderByIdDesc()
                    .orElseThrow(() -> {
                        auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.DENIED, 
                                "Contact Us update failed: entry not found", request);
                        return new ContactUsNotFoundException("No Contact Us entry found");
                    });

            // Store original values for audit
            String originalTitle = contactUs.getTitle();
            int originalFieldCount = contactUs.getFormFields().size();

            // Update contact us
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

            // Audit successful update
            String auditDetails = String.format("Contact Us updated: fields changed from %d to %d", 
                    originalFieldCount, newFields.size());
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.SUCCESS, 
                    auditDetails, request);

            ContactUsDto responseDto = mapToContactUsDto(contactUs);
            return ResponseBuilder.build(HttpStatus.OK, "Successfully Updated Contact Us", responseDto);

        } catch (ContactUsNotFoundException e) {
            throw e; // Re-throw with audit already logged
        } catch (Exception e) {
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.DENIED, 
                    "Contact Us update failed: " + e.getMessage(), request);
            logger.error("Contact Us update failed for user {}: {}", 
                    currentUser != null ? currentUser.getEmail() : "unknown", e.getMessage(), e);
            throw new RuntimeException("Failed to update Contact Us", e);
        }
    }

    @Override
    @Transactional
    public ResponseEntity<?> deleteContactFormField(Long contactUsId, Long fieldId, HttpServletRequest request) {
        User currentUser = getCurrentUser();
        
        try {
            ContactUs contactUs = contactUsRepo.findById(contactUsId)
                    .orElseThrow(() -> {
                        auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.DENIED, 
                                "Form field deletion failed: ContactUs not found (ID: " + contactUsId + ")", request);
                        return new ContactUsNotFoundException("ContactUs entry not found");
                    });

            // Find the field to be deleted for audit purposes
            ContactFormField fieldToDelete = contactUs.getFormFields().stream()
                    .filter(field -> field.getId().equals(fieldId))
                    .findFirst()
                    .orElse(null);

            boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));
            if (!removed) {
                auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.DENIED, 
                        "Form field deletion failed: field not found (ID: " + fieldId + ")", request);
                throw new ContactFormFieldNotFoundException("Form field not found");
            }

            contactUsRepo.save(contactUs);

            // Audit successful deletion
            String fieldLabel = fieldToDelete != null ? fieldToDelete.getLabel() : "Unknown";
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.SUCCESS, 
                    String.format("Form field deleted: '%s' (ID: %d)", fieldLabel, fieldId), request);

            return ResponseBuilder.build(HttpStatus.OK, "Form field deleted successfully", null);

        } catch (ContactUsNotFoundException | ContactFormFieldNotFoundException e) {
            throw e; // Re-throw with audit already logged
        } catch (Exception e) {
            auditLogger.logForUser(currentUser, AuditAction.CONTACT_US_UPDATED, AuditStatus.DENIED, 
                    "Form field deletion failed: " + e.getMessage(), request);
            logger.error("Form field deletion failed for user {}: {}", 
                    currentUser != null ? currentUser.getEmail() : "unknown", e.getMessage(), e);
            throw new RuntimeException("Failed to delete form field", e);
        }
    }

    @Override
    @Transactional
    public ResponseEntity<?> createAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request) {
        User currentUser = getCurrentUser();
        
        try {
            // Check if About Us already exists
            if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
                auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                        "About Us creation failed: already exists", request);
                throw new AboutUsAlreadyExistsException("About Us already exists");
            }

            AboutUs aboutUs = new AboutUs();
            aboutUs.setTitle(dto.getTitle());
            aboutUs.setDescription(dto.getDescription());

            // Handle file upload
            String imageInfo = "no image";
            if (file != null && !file.isEmpty()) {
                String filename = StringUtils.cleanPath(file.getOriginalFilename());
                String ext = StringUtils.getFilenameExtension(filename);
                
                if (ext == null) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                            "About Us creation failed: invalid file extension", request);
                    throw new InvalidFileFormatException("Image must be a valid image file (jpg, jpeg, png)");
                }

                ext = ext.trim().toLowerCase();
                if (!Set.of("jpg","jpeg","png").contains(ext)) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                            "About Us creation failed: unsupported file type (" + ext + ")", request);
                    throw new InvalidFileFormatException("Image must be a valid image file (jpg, jpeg, png)");
                }

                String contentType = file.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                            "About Us creation failed: file is not an image", request);
                    throw new InvalidFileFormatException("File is not an image");
                }

                try {
                    String imageUrl = s3Service.uploadFile(file, "about-us-images");
                    aboutUs.setImage(imageUrl);
                    imageInfo = String.format("image uploaded (%s, %.2f KB)", ext.toUpperCase(), file.getSize() / 1024.0);
                } catch (IOException e) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                            "About Us creation failed: file upload error", request);
                    throw new FileUploadException("File upload error");
                }
            }

            aboutUs.setMission(dto.getMission());
            aboutUs.setVision(dto.getVision());
            aboutUs.setOurStory(dto.getOurStory());
            aboutUs.setWhyChoose(dto.getWhyChoose());

            AboutUs saved = aboutUsRepo.save(aboutUs);

            // Audit successful creation
            auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.SUCCESS, 
                    String.format("About Us created: title='%s', %s", dto.getTitle(), imageInfo), request);

            return ResponseBuilder.build(HttpStatus.CREATED, "AboutUs added successfully", saved);

        } catch (AboutUsAlreadyExistsException | InvalidFileFormatException | FileUploadException e) {
            throw e; // Re-throw with audit already logged
        } catch (Exception e) {
            auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_CREATED, AuditStatus.DENIED, 
                    "About Us creation failed: " + e.getMessage(), request);
            logger.error("About Us creation failed for user {}: {}", 
                    currentUser != null ? currentUser.getEmail() : "unknown", e.getMessage(), e);
            throw new RuntimeException("Failed to create About Us", e);
        }
    }

    @Override
    @Transactional
    public ResponseEntity<?> updateAboutUs(AboutUsDto dto, MultipartFile file, HttpServletRequest request) {
        User currentUser = getCurrentUser();
        
        try {
            AboutUs aboutUs = aboutUsRepo.findTopByOrderByIdDesc()
                    .orElseThrow(() -> {
                        auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                                "About Us update failed: entry not found", request);
                        return new AboutUsNotFoundException("No About Us entry found");
                    });

            // Store original values for audit
            String originalTitle = aboutUs.getTitle();
            boolean hadImage = aboutUs.getImage() != null;

            aboutUs.setTitle(dto.getTitle());
            aboutUs.setDescription(dto.getDescription());

            // Handle file upload/replacement
            String imageInfo = hadImage ? "image unchanged" : "no image";
            if (file != null && !file.isEmpty()) {
                String filename = StringUtils.cleanPath(file.getOriginalFilename());
                String ext = StringUtils.getFilenameExtension(filename);
                
                if (ext == null) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                            "About Us update failed: invalid file extension", request);
                    throw new InvalidFileFormatException("Image must be a valid image file (jpg, jpeg, png)");
                }
                
                ext = ext.trim().toLowerCase();
                if (!Set.of("jpg","jpeg","png").contains(ext)) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                            "About Us update failed: unsupported file type (" + ext + ")", request);
                    throw new InvalidFileFormatException("Image must be a valid image file (jpg, jpeg, png)");
                }
                
                String contentType = file.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                            "About Us update failed: file is not an image", request);
                    throw new InvalidFileFormatException("File is not an image");
                }

                try {
                    // Delete old image if exists
                    if (aboutUs.getImage() != null) {
                        s3Service.deleteFile(aboutUs.getImage());
                    }
                    
                    String imageUrl = s3Service.uploadFile(file, "about-us-images");
                    aboutUs.setImage(imageUrl);
                    imageInfo = String.format("image %s (%s, %.2f KB)", 
                            hadImage ? "replaced" : "added", ext.toUpperCase(), file.getSize() / 1024.0);
                } catch (IOException e) {
                    auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                            "About Us update failed: file upload error", request);
                    throw new FileUploadException("File upload error");
                }
            }

            aboutUs.setMission(dto.getMission());
            aboutUs.setVision(dto.getVision());
            aboutUs.setOurStory(dto.getOurStory());
            aboutUs.setWhyChoose(dto.getWhyChoose());

            aboutUsRepo.save(aboutUs);

            // Audit successful update
            String auditDetails = String.format("About Us updated: title='%s', %s", dto.getTitle(), imageInfo);
            auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.SUCCESS, 
                    auditDetails, request);

            return ResponseBuilder.build(HttpStatus.OK, "AboutUs updated successfully", aboutUs);

        } catch (AboutUsNotFoundException | InvalidFileFormatException | FileUploadException e) {
            throw e; // Re-throw with audit already logged
        } catch (Exception e) {
            auditLogger.logForUser(currentUser, AuditAction.ABOUT_US_UPDATED, AuditStatus.DENIED, 
                    "About Us update failed: " + e.getMessage(), request);
            logger.error("About Us update failed for user {}: {}", 
                    currentUser != null ? currentUser.getEmail() : "unknown", e.getMessage(), e);
            throw new RuntimeException("Failed to update About Us", e);
        }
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