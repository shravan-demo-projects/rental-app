package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.globalexception.AboutUsAlreadyExistsException;
import com.rental.globalexception.AboutUsNotFoundException;
import com.rental.globalexception.ContactFormFieldNotFoundException;
import com.rental.globalexception.ContactUsAlreadyExistsException;
import com.rental.globalexception.ContactUsNotFoundException;
import com.rental.globalexception.FileUploadException;
import com.rental.globalexception.InvalidFileFormatException;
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
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;


@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private ContactUsRepository contactUsRepo;
    
    @Autowired
    private AboutUsRepository aboutUsRepo;
    
    @Autowired
    private S3Service s3Service;

    @Override
    public ResponseEntity<?> createContactUs(ContactUsDto contactUsDto) {
        if (contactUsRepo.findTopByOrderByIdDesc().isPresent()) {
        	throw new ContactUsAlreadyExistsException("Contact Us already exists");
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
    public ResponseEntity<?> updateContactUs(ContactUsDto contactUsDto) {
        ContactUs contactUs = contactUsRepo.findTopByOrderByIdDesc()
                .orElseThrow(() -> new ContactUsNotFoundException("No Contact Us entry found"));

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
    public ResponseEntity<?> deleteContactFormField(Long contactUsId, Long fieldId) {
        ContactUs contactUs = contactUsRepo.findById(contactUsId)
                .orElseThrow(() -> new ContactUsNotFoundException("ContactUs entry not found"));

        boolean removed = contactUs.getFormFields().removeIf(field -> field.getId().equals(fieldId));
        if (!removed) {
            throw new ContactFormFieldNotFoundException("Form field not found");
        }

        contactUsRepo.save(contactUs);
        return ResponseBuilder.build(HttpStatus.OK, "Form field deleted successfully", null);
    }

 @Override
 @Transactional
 public ResponseEntity<?> createAboutUs(AboutUsDto dto, MultipartFile file) {
     if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
         throw new AboutUsAlreadyExistsException("About Us already exists");
     }

     AboutUs aboutUs = new AboutUs();
     aboutUs.setTitle(dto.getTitle());
     aboutUs.setDescription(dto.getDescription());

     if (file != null && !file.isEmpty()) {
         // 1) Clean up the filename
         String filename = StringUtils.cleanPath(file.getOriginalFilename());

         // 2) Pull out the extension
         String ext = StringUtils.getFilenameExtension(filename);
         if (ext == null) {
             throw new InvalidFileFormatException(
                 "Image must be a valid image file (jpg, jpeg, png)"
             );
         }

         // 3) Normalize and check
         ext = ext.trim().toLowerCase();
         if (!Set.of("jpg","jpeg","png").contains(ext)) {
             throw new InvalidFileFormatException(
                 "Image must be a valid image file (jpg, jpeg, png)"
             );
         }

         // 4) (Optional) check Content‐Type too
         String contentType = file.getContentType();
         if (contentType == null || !contentType.startsWith("image/")) {
             throw new InvalidFileFormatException("File is not an image");
         }

         try {
             String imageUrl = s3Service.uploadFile(file, "about-us-images");
             aboutUs.setImage(imageUrl);
         } catch (IOException e) {
             throw new FileUploadException("File upload error");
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
 public ResponseEntity<?> updateAboutUs(AboutUsDto dto, MultipartFile file) {
     AboutUs aboutUs = aboutUsRepo.findTopByOrderByIdDesc()
         .orElseThrow(() -> new AboutUsNotFoundException("No About Us entry found"));

     aboutUs.setTitle(dto.getTitle());
     aboutUs.setDescription(dto.getDescription());

     if (file != null && !file.isEmpty()) {
         String filename = StringUtils.cleanPath(file.getOriginalFilename());
         String ext = StringUtils.getFilenameExtension(filename);
         if (ext == null) {
             throw new InvalidFileFormatException(
                 "Image must be a valid image file (jpg, jpeg, png)"
             );
         }
         ext = ext.trim().toLowerCase();
         if (!Set.of("jpg","jpeg","png").contains(ext)) {
             throw new InvalidFileFormatException(
                 "Image must be a valid image file (jpg, jpeg, png)"
             );
         }
         String contentType = file.getContentType();
         if (contentType == null || !contentType.startsWith("image/")) {
             throw new InvalidFileFormatException("File is not an image");
         }

         try {
             if (aboutUs.getImage() != null) {
                 s3Service.deleteFile(aboutUs.getImage());
             }
             String imageUrl = s3Service.uploadFile(file, "about-us-images");
             aboutUs.setImage(imageUrl);
         } catch (IOException e) {
             throw new FileUploadException("File upload error");
         }
     }

     aboutUs.setOurMission(dto.getOurMission());
     aboutUs.setOurVision(dto.getOurVision());
     aboutUs.setOurStory(dto.getOurStory());

     aboutUsRepo.save(aboutUs);
     return ResponseBuilder.build(HttpStatus.OK, "AboutUs updated successfully", aboutUs);
 }

    
//    @Override
//    @Transactional
//    public ResponseEntity<?> createAboutUs(AboutUsDto dto, MultipartFile file) {
//        if (aboutUsRepo.findTopByOrderByIdDesc().isPresent()) {
//            throw new AboutUsAlreadyExistsException("About Us already exists");
//        }
//
//        AboutUs aboutUs = new AboutUs();
//        aboutUs.setTitle(dto.getTitle());
//        aboutUs.setDescription(dto.getDescription());
//
//        if (file != null && !file.isEmpty()) {
//            String extension = getFileExtension(file.getOriginalFilename());
//            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
//                throw new InvalidFileFormatException("Invalid file format");
//            }
//            try {
//                String imageUrl = s3Service.uploadFile(file, "about-us-images");
//                aboutUs.setImage(imageUrl);
//            } catch (IOException e) {
//                throw new FileUploadException("File upload error");
//            }
//        }
//
//        aboutUs.setOurMission(dto.getOurMission());
//        aboutUs.setOurVision(dto.getOurVision());
//        aboutUs.setOurStory(dto.getOurStory());
//
//        AboutUs saved = aboutUsRepo.save(aboutUs);
//        return ResponseBuilder.build(HttpStatus.CREATED, "AboutUs added successfully", saved);
//    }
//
//
//    @Override
//    @Transactional
//    public ResponseEntity<?> updateAboutUs(AboutUsDto dto, MultipartFile file) {
//        AboutUs aboutUs = aboutUsRepo.findTopByOrderByIdDesc()
//                .orElseThrow(() -> new AboutUsNotFoundException("No About Us entry found"));
//
//        aboutUs.setTitle(dto.getTitle());
//        aboutUs.setDescription(dto.getDescription());
//
//        if (file != null && !file.isEmpty()) {
//            String extension = getFileExtension(file.getOriginalFilename());
//            if (!List.of("jpg", "jpeg", "png").contains(extension)) {
//                throw new InvalidFileFormatException("Invalid file format");
//            }
//            try {
//                if (aboutUs.getImage() != null) {
//                    s3Service.deleteFile(aboutUs.getImage());
//                }
//                String imageUrl = s3Service.uploadFile(file, "about-us-images");
//                aboutUs.setImage(imageUrl);
//            } catch (IOException e) {
//                throw new FileUploadException("File upload error");
//            }
//        }
//
//        aboutUs.setOurMission(dto.getOurMission());
//        aboutUs.setOurVision(dto.getOurVision());
//        aboutUs.setOurStory(dto.getOurStory());
//
//        aboutUsRepo.save(aboutUs);
//        return ResponseBuilder.build(HttpStatus.OK, "AboutUs updated successfully", aboutUs);
//    }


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
