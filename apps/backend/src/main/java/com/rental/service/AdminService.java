package com.rental.service;


import org.springframework.http.ResponseEntity;

import com.rental.entity.ContactUs;

public interface AdminService {


    public ResponseEntity<ContactUs> addContactSettings(ContactUs contactUs);

}
