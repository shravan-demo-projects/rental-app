package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.dto.UserProfileDto;
import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.serviceimpl.UserServiceImpl;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Validated
@RestController
public class UserController {

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private UserRepository userRepo;


    @GetMapping("/contact-us")
    public ResponseEntity<SuccessResponse> getContactUs() {
        return userService.getContactUs();
    }

    @PostMapping("/contact-us/submit")
    public ResponseEntity<SuccessResponse> contactFormSubmission(@Valid @RequestBody ContactFormSubmissionDto contactFormSubmissionDto) {
        return userService.contactFormSubmission(contactFormSubmissionDto);
    }

    @GetMapping("/about-us")
    public ResponseEntity<SuccessResponse> getAboutUs(){
        return userService.getAboutUs();
    }

    @GetMapping("/hello")
    public String getHello() {
        return "Hello";
    }

   
    @GetMapping("/getuserbyid/{id}")
    public ResponseEntity<SuccessResponse> getUser(@PathVariable Long id){
        return userService.getUser(id);
    }
    
   
    @GetMapping("/getuserbyemail")
    public ResponseEntity<SuccessResponse> getUserByEmail(
            @Valid @RequestParam 
            @Email(message = "Invalid email format") 
            @NotBlank(message = "Email is required") String email) {
        return userService.getUserByEmail(email);
    }

    @GetMapping("/profile/me")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> me(@AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        UserProfileDto dto = new UserProfileDto(
                user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), user.isVerified(), user.getRoles()
        );
        return ResponseBuilder.build(HttpStatus.OK, "Profile fetched", dto);
    }
    
 // Optional: resend email-change verification
    @PostMapping("/profile/resend-email-change")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> resendEmailChange(@AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.resendEmailChangeVerification(user);
    }
    
    @PutMapping("/profile/update")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> updateUserProfile(@AuthenticationPrincipal UserDetails userDetails,
                                                             @Valid @RequestBody UpdateProfileDTO dto) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.updateUserProfile(user.getId(), dto);
    }
    
    @PutMapping("/profile/change-password")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<?> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                                          @Valid @RequestBody ChangePasswordDTO dto) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.changeUserPassword(user, dto);
    }
}