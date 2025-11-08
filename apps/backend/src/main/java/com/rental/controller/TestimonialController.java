package com.rental.controller;

import com.rental.dto.SuccessResponse;
import com.rental.dto.TestimonailDTO;
import com.rental.entity.Testimonial;
import com.rental.service.AdminService;
import com.rental.serviceimpl.UserServiceImpl;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/testimonial")
public class TestimonialController {

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private AdminService adminService;

    // --- Public Endpoints ---

    @GetMapping
    @PreAuthorize("permitAll()")
    public ResponseEntity<SuccessResponse> getAllApprovedTestimonials() {
        List<Testimonial> testimonials = userService.getAllApprovedTestimonials();
        if (testimonials == null || testimonials.isEmpty()) {
            return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "No testimonials found.", null));
        }
        return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "Testimonials", testimonials));
    }

    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<SuccessResponse> getById(@PathVariable Long id) {
        Optional<Testimonial> t = userService.getTestimonialById(id);
        if (t.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new SuccessResponse(HttpStatus.NOT_FOUND.value(), "Testimonial not found. id: " + id, null));
        }
        return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "Testimonial", t.get()));
    }

    @PostMapping
    @PreAuthorize("permitAll()")
    public ResponseEntity<SuccessResponse> createTestimonial(@AuthenticationPrincipal UserDetails userDetails,
                                                             @Valid @RequestBody TestimonailDTO dto) {
        Testimonial created = adminService.createTestimonial(userDetails.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SuccessResponse(HttpStatus.CREATED.value(), "Testimonial created successfully", created));
    }

    // --- Admin Endpoints ---

    @GetMapping("/all")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<SuccessResponse> getAllTestimonials() {
        List<Testimonial> allTestimonials = adminService.getAllTestimonials();
        if (allTestimonials == null || allTestimonials.isEmpty()) {
            return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "No testimonials found.", null));
        }
        return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "Testimonials", allTestimonials));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<SuccessResponse> update(@PathVariable Long id, @Valid @RequestBody Testimonial dto) {
        Testimonial updated = adminService.updateTestimonial(null, id, dto); // userDetails not needed here for admin
        return ResponseEntity.ok(new SuccessResponse(HttpStatus.OK.value(), "Testimonial updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<SuccessResponse> delete(@PathVariable Long id) {
        return adminService.deleteTestimonial(id);
    }
}