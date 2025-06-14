package com.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.ContactFormSubmission;

@Repository
public interface ContactFormSubmissionRepository extends JpaRepository<ContactFormSubmission, Long> {

	
}
