package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rental.entity.ContactUs;
import com.rental.serviceimpl.AdminServiceImpl;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminController {

    @Autowired
    private AdminServiceImpl adminService;

    @PostMapping("/contactsettings")
    public ResponseEntity<ContactUs> addContactSettings(@RequestBody ContactUs contactUs) {
       return adminService.addContactSettings(contactUs);

    }
}