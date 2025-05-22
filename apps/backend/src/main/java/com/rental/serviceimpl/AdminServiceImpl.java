package com.rental.serviceimpl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.rental.entity.ContactUs;
import com.rental.repository.ContactUsRepository;
import com.rental.service.AdminService;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private ContactUsRepository contactUsRepo;

    public ResponseEntity<ContactUs> addContactSettings(ContactUs contactUs) {
                ContactUs savecontactUs=new ContactUs();
                savecontactUs.setTitle(contactUs.getTitle());
                savecontactUs.setSusbtitle(contactUs.getSusbtitle());
                savecontactUs.setEmail(contactUs.getEmail());
                savecontactUs.setPhone(contactUs.getPhone());
                savecontactUs.setAddress(contactUs.getAddress());
                savecontactUs.setGoogleMap(contactUs.getGoogleMap());
                savecontactUs.setFormFields(contactUs.getFormFields());

                contactUsRepo.save(savecontactUs);
                return new ResponseEntity<ContactUs>(savecontactUs, HttpStatus.OK);
    }


}
