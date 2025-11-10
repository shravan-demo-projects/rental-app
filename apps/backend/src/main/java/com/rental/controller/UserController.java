package com.rental.controller;

import com.rental.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.serviceimpl.UserServiceImpl;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import com.rental.service.ReferralService;

import java.util.List;
import java.util.Optional;

@Validated
@RestController
public class UserController {

    @Autowired
    private ReferralService referralService;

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

    @PutMapping("/profile/update")
    public ResponseEntity<SuccessResponse> updateUserProfile(@AuthenticationPrincipal UserDetails userDetails,
                                                             @Valid @RequestBody UpdateProfileDTO dto) {
        String email = userDetails.getUsername();

        Optional<User> optionalUser = userRepo.findByEmail(email);
        if(optionalUser.isEmpty()){
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new SuccessResponse(
                            HttpStatus.NOT_FOUND.value(),
                            "User "+email+" doesn't exist.",
                            null));
        }
        return userService.updateUserProfile(optionalUser.get().getId(), dto);
    }
  
    
    @PutMapping("/profile/change-password")
    public ResponseEntity<?> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                                          @Valid @RequestBody ChangePasswordDTO dto) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.changeUserPassword(user, dto);
    }

    @PostMapping("referrals/apply")
    public ResponseEntity<SuccessResponse> applyReferral(@AuthenticationPrincipal UserDetails userDetails,
                                                @RequestBody ReferralRequestDto dto) {
        if (userDetails.getUsername().equals(dto.getReferredEmail())){
            return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
                    .body(new SuccessResponse(
                            HttpStatus.NOT_ACCEPTABLE.value(),
                            "User cannot refer themselves.",
                            null
                    ));
        }
        String str = referralService.applyReferral(userDetails.getUsername(), dto);
        if(str.equals("Referral program is currently disabled")){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new SuccessResponse(
                    HttpStatus.FORBIDDEN.value(),
                    "Referral program is currently disabled.",
                    str
            ));
        }
        return ResponseEntity.status(HttpStatus.OK)
                .body(new SuccessResponse(
                        HttpStatus.OK.value(),
                        "",
                        str
                ));
    }

    @GetMapping("/referrals/coupons")
    public ResponseEntity<SuccessResponse> getCoupons(@AuthenticationPrincipal UserDetails userDetails) {
        List<CouponDto> coupons = referralService.getAvailableCoupons(userDetails.getUsername());
        if (coupons == null || coupons.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.OK)
                    .body(new SuccessResponse(
                            HttpStatus.OK.value(),
                            "No coupons available for this user.",
                            null
                    ));
        }
        return ResponseEntity.ok(
                new SuccessResponse(
                        HttpStatus.OK.value(),
                        "Coupons fetched successfully.",
                        coupons
                )
        );
    }
}
