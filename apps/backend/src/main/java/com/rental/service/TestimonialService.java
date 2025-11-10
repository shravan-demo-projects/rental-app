package com.rental.service;

import org.springframework.http.ResponseEntity;
import com.rental.dto.SuccessResponse;
import com.rental.dto.TestimonialDTO;
import com.rental.entity.Testimonial;

import java.util.List;
import java.util.Optional;

public interface TestimonialService {
    
    public List<Testimonial> getAllApprovedTestimonials();

    public Optional<Testimonial> getTestimonialById(Long id);

    public List<Testimonial> getAllTestimonials();

    public Testimonial createTestimonial(String userEmail, TestimonialDTO dto);

    public Testimonial updateTestimonial(String userEmail, Long id, Testimonial dto);

    public ResponseEntity<SuccessResponse> deleteTestimonial(Long id);
}
