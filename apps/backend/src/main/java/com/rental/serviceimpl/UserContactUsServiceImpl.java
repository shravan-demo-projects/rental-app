package com.rental.serviceimpl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.rental.entity.ContactFormSubmission;
import com.rental.entity.ContactUs;
import com.rental.repository.ContactUsRepository;
import com.rental.service.UserContactService;

@Service
public class UserContactUsServiceImpl implements UserContactService{

    @Autowired
    private ContactUsRepository contactUsRepo;

    @Autowired
    private ContactUsSubmissionRepository contSubmissionRepo;
    
    public ResponseEntity<ContactUs> getContactSettings() {
		
    	List<ContactUs> contactUs=contactUsRepo.findAll();
    	ContactUs contactUs2=new ContactUs();
        for(ContactUs contactUs1:contactUs) {
        	
        	contactUs2.setTitle(contactUs1.getTitle());
        	contactUs2.setSusbtitle(contactUs2.getSusbtitle());
        	contactUs2.setEmail(contactUs1.getEmail());
        	contactUs2.setPhone(contactUs1.getPhone());
        	contactUs2.setAddress(contactUs1.getAddress());
        	contactUs2.setGoogleMap(contactUs1.getGoogleMap());
        	contactUs2.setFormFields(contactUs1.getFormFields());	
        }
         
        return new ResponseEntity<>(contactUs2,HttpStatus.OK);
      }

	public ResponseEntity<ContactFormSubmission> contactFormSubmission(ContactFormSubmission contactFormSubmission) {
		
		ContactFormSubmission contactFormSubmission1=new ContactFormSubmission();
		contactFormSubmission1.setName(contactFormSubmission.getName());
		contactFormSubmission1.setEmail(contactFormSubmission.getEmail());
		contactFormSubmission1.setPhone(contactFormSubmission.getPhone());
		contactFormSubmission1.setSubject(contactFormSubmission.getSubject());
		contactFormSubmission1.setMessage(contactFormSubmission.getMessage());
		
		contSubmissionRepo.save(contactFormSubmission1);
		
		return new ResponseEntity<ContactFormSubmission>(contactFormSubmission1,HttpStatus.OK);
	}

}
