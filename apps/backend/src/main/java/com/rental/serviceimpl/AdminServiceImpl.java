package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.repository.*;
import com.rental.service.AdminService;
import jakarta.transaction.Transactional;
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

    @Autowired
    private ContactUsRepository contactUsRepo;
    
    @Autowired
    private AboutUsRepository aboutUsRepo;
    
    @Autowired
    private S3Service s3Service;

    @Override
    public ResponseEntity<SuccessResponse> createContactUs(ContactUsDto contactUsDto) {
        if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
            return ResponseBuilder.build(HttpStatus.CONFLICT, "Contact Us already exists", null);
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

        return ResponseBuilder.build(HttpStatus.CREATED, "Successfully Created Contact Us", responseDto);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateContactUs(ContactUsDto contactUsDto) {
        Optional<ContactUs> optional = contactUsRepo.findTopByOrderByIdDesc();
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No Contact Us entry found", null);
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
        return ResponseBuilder.build(HttpStatus.OK, "Successfully Updated Contact Us", responseDto);
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteContactFormField(Long contactUsId, Long fieldId) {
        Optional<ContactUs> optional = contactUsRepo.findById(contactUsId);
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "ContactUs entry not found", null);
        }

        ContactUs contactUs = optional.get();
        boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));

        if (!removed) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Form field not found", null);
        }

        contactUsRepo.save(contactUs);
        return ResponseBuilder.build(HttpStatus.OK, "Form field deleted successfully", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> createAboutUs(AboutUsDto dto, MultipartFile file) {
        if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
            return ResponseBuilder.build(HttpStatus.CONFLICT, "About Us already exists", null);
        }

        AboutUs aboutUs = new AboutUs();
        aboutUs.setTitle(dto.getTitle());
        aboutUs.setDescription(dto.getDescription());

        if (file != null && !file.isEmpty()) {
            String extension = getFileExtension(file.getOriginalFilename());
            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid file format", null);
            }
            try {
                String imageUrl = s3Service.uploadFile(file, "about-us-images");
                aboutUs.setImage(imageUrl);
            } catch (IOException e) {
                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "File upload error", null);
            }
        }

        aboutUs.setOurMission(dto.getOurMission());
        aboutUs.setOurVision(dto.getOurVision());
        aboutUs.setOurStory(dto.getOurStory());

        AboutUs saved = aboutUsRepo.save(aboutUs);
        return ResponseBuilder.build(HttpStatus.CREATED, "AboutUs added successfully", saved);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateAboutUs(AboutUsDto dto, MultipartFile file) {
        Optional<AboutUs> optional = aboutUsRepo.findTopByOrderByIdDesc();
        if (optional.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.NOT_FOUND, "No About Us entry found", null);
        }

        AboutUs aboutUs = optional.get();
        aboutUs.setTitle(dto.getTitle());
        aboutUs.setDescription(dto.getDescription());

        if (file != null && !file.isEmpty()) {
            String extension = getFileExtension(file.getOriginalFilename());
            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid file format", null);
            }
            try {
                if (aboutUs.getImage() != null) s3Service.deleteFile(aboutUs.getImage());
                String imageUrl = s3Service.uploadFile(file, "about-us-images");
                aboutUs.setImage(imageUrl);
            } catch (IOException e) {
                return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "File upload error", null);
            }
        }

        aboutUs.setOurMission(dto.getOurMission());
        aboutUs.setOurVision(dto.getOurVision());
        aboutUs.setOurStory(dto.getOurStory());

        aboutUsRepo.save(aboutUs);
        return ResponseBuilder.build(HttpStatus.OK, "AboutUs updated successfully", aboutUs);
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
