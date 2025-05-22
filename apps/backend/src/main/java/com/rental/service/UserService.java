package com.rental.service;

import org.springframework.http.ResponseEntity;

import com.rental.entity.ContactUs;

public interface UserService {

     public ResponseEntity<ContactUs> getContactSettings();

}
