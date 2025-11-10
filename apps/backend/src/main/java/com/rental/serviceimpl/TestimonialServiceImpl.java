package com.rental.serviceimpl;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.TestimonialDTO;
import com.rental.entity.Testimonial;
import com.rental.entity.User;
import com.rental.enums.TestimonialStatus;
import com.rental.globalexception.TestimonialNotFoundException;
import com.rental.repository.TestimonialRepository;
import com.rental.repository.UserRepository;
import com.rental.service.TestimonialService;

@Service
public class TestimonialServiceImpl implements TestimonialService {
    
    @Autowired
    private TestimonialRepository testimonialRepo;

    @Autowired
    private UserRepository userRepository;

    @Override
    public List<Testimonial> getAllApprovedTestimonials() {
        return testimonialRepo.findByStatus(TestimonialStatus.APPROVED);
    }

    @Override
    public Optional<Testimonial> getTestimonialById(Long id) {
        return testimonialRepo.findById(id);
    }

    @Override
    public List<Testimonial> getAllTestimonials() {
        return testimonialRepo.findAll();
    }

    @Override
    public Testimonial createTestimonial(String userEmail, TestimonialDTO dto) {
        Testimonial t = new Testimonial();
        t.setQuote(dto.getQuote());
        t.setName(dto.getName());
        t.setUserEmail(userEmail);
        t.setLocation(dto.getLocation());
        t.setRating(dto.getRating());

        Optional<User> user = userRepository.findByEmail(userEmail);
        if (user.isPresent() && user.get().getImageUrl() != null && !user.get().getImageUrl().isBlank()) {
            t.setImageUrl(user.get().getImageUrl());
        } else {
            t.setImageUrl("https://rental-app-bucket00.s3.ap-south-1.amazonaws.com/product-images/3f7c1cc0-ec01-4cd3-b6dd-028b72898f9e.jpg");
        }

        return testimonialRepo.save(t);
    }

    @Override
    public Testimonial updateTestimonial(String userEmail, Long id, Testimonial dto) {
        Testimonial t = testimonialRepo.findById(id).orElseThrow(() -> new TestimonialNotFoundException("No Testimonial entry found, id: " + id));

        t.setQuote(dto.getQuote());
        t.setName(dto.getName());
        t.setLocation(dto.getLocation());
        t.setRating(dto.getRating());
        t.setStatus(dto.getStatus());

        return testimonialRepo.save(t);
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteTestimonial(Long id) {
        if (!testimonialRepo.existsById(id)) {
            throw new TestimonialNotFoundException("No Testimonial entry found, id: " + id);
        }
        testimonialRepo.deleteById(id);
        return ResponseBuilder.build(HttpStatus.OK, "Testimonial deleted successfully", null);
    }
}
