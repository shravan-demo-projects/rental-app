package com.rental.serviceimpl;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.ContactFormSubmission;

@Repository
public interface ContactUsSubmissionRepository extends JpaRepository<ContactFormSubmission, Long>{

}
