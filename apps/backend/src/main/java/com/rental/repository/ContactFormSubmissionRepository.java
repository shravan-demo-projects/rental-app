package com.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;

import com.rental.dto.ContactUsDto;
import com.rental.entity.ContactFormSubmission;

@Repository
public interface ContactFormSubmissionRepository extends JpaRepository<ContactFormSubmission, Long> {

	
}
