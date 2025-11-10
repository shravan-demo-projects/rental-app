package com.rental.repository;

import com.rental.entity.Testimonial;
import com.rental.enums.TestimonialStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestimonialRepository extends JpaRepository<Testimonial, Long> {
    List<Testimonial> findByStatus(TestimonialStatus status);
}