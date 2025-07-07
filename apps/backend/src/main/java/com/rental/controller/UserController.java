//package com.rental.controller;
//
//import java.util.List;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.security.core.annotation.AuthenticationPrincipal;
//import org.springframework.security.core.userdetails.UserDetails;
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.PathVariable;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.PutMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.RestController;
//import com.rental.dto.AboutUsDto;
//import com.rental.dto.ChangePasswordDTO;
//import com.rental.dto.ContactFormSubmissionDto;
//import com.rental.dto.ContactUsDto;
//import com.rental.dto.UpdateProfileDTO;
//import com.rental.entity.User;
//import com.rental.repository.UserRepository;
//import com.rental.serviceimpl.UserServiceImpl;
//import jakarta.validation.Valid;
//
//@RestController
//public class UserController {
//
//	@Autowired
//	private UserServiceImpl userService;
//	
//	@Autowired
//	private UserRepository userRepo;
//	
//	
//	    @GetMapping("/contact-us")
//	    public ResponseEntity<List<ContactUsDto>> getContactUs() {
//	        return userService.getContactUs();
//	    }
//	
//	   @PostMapping("/contact-us/submit")
//	   public ResponseEntity<String> contactFormSubmission(@Valid @RequestBody ContactFormSubmissionDto contactFormSubmissionDto) {
//		    return userService.contactFormSubmission(contactFormSubmissionDto);
//		}
//
//	   @GetMapping("/about-us")
//	   public ResponseEntity<List<AboutUsDto>> getAboutUs(){
//		   
//		   return userService.getAboutUs();
//	   }
//	   
//	   @GetMapping("/hello")
//	   public String getHello() {
//		   
//		   return "Hello";
//	   }
//	   
//	   @GetMapping("/getuserbyid/{id}")
//	   public ResponseEntity<User> getUser(@PathVariable Long id){
//		   return userService.getUser(id);
//	   }
//	   
//	   @GetMapping("/getuserbyemail")
//	   public ResponseEntity<User> getUserByEmail(@RequestParam String email) {
//		   
//		   return userService.getUserByEmail(email);
//		   
//		}
//	   
//	   @PutMapping("/profile/update")
//	   @PreAuthorize("hasAuthority('USER')")
//	   public ResponseEntity<String> updateUserProfile(@AuthenticationPrincipal UserDetails userDetails,
//	                                                  @Valid @RequestBody UpdateProfileDTO dto) {
//	       String email = userDetails.getUsername();
//	       User user = userRepo.findByEmail(email)
//	               .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//	       return userService.updateUserProfile(user.getId(), dto);
//	   }
//
//	   @PutMapping("/profile/change-password")
//	   @PreAuthorize("hasAuthority('USER')")
//	   public ResponseEntity<String> changePassword(@AuthenticationPrincipal UserDetails userDetails,
//	                                                @Valid @RequestBody ChangePasswordDTO dto) {
//	       String email = userDetails.getUsername();
//	       User user = userRepo.findByEmail(email)
//	               .orElseThrow(() -> new UsernameNotFoundException("User not found"));
//	       return userService.changeUserPassword(user, dto);
//	   }
//}

package com.rental.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.rental.dto.AboutUsDto;
import com.rental.dto.ChangePasswordDTO;
import com.rental.dto.ContactFormSubmissionDto;
import com.rental.dto.ContactUsDto;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UpdateProfileDTO;
import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.serviceimpl.UserServiceImpl;
import jakarta.servlet.http.HttpServletRequest; // Import HttpServletRequest
import jakarta.validation.Valid;

@RestController
public class UserController {

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private UserRepository userRepo;


    @GetMapping("/contact-us")
    public ResponseEntity<SuccessResponse> getContactUs(HttpServletRequest request) {
        return userService.getContactUs(request);
    }

    @PostMapping("/contact-us/submit")
    public ResponseEntity<SuccessResponse> contactFormSubmission(@Valid @RequestBody ContactFormSubmissionDto contactFormSubmissionDto, HttpServletRequest request) {
        return userService.contactFormSubmission(contactFormSubmissionDto, request);
    }

    @GetMapping("/about-us")
    public ResponseEntity<SuccessResponse> getAboutUs(HttpServletRequest request){
        return userService.getAboutUs(request);
    }

    @GetMapping("/hello")
    public String getHello() {
        // This method still returns a String. If you want it to return SuccessResponse, you'd need to
        // make it go through the service layer or use ResponseBuilder directly here.
        return "Hello";
    }

    @GetMapping("/getuserbyid/{id}")
    public ResponseEntity<SuccessResponse> getUser(@PathVariable Long id, HttpServletRequest request){
        return userService.getUser(id, request);
    }

    @GetMapping("/getuserbyemail")
    public ResponseEntity<SuccessResponse> getUserByEmail(@RequestParam String email, HttpServletRequest request) {
        return userService.getUserByEmail(email, request);
    }

    @PutMapping("/profile/update")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> updateUserProfile(@AuthenticationPrincipal UserDetails userDetails,
                                                             @Valid @RequestBody UpdateProfileDTO dto,
                                                             HttpServletRequest request) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.updateUserProfile(user.getId(), dto, request);
    }

    @PutMapping("/profile/change-password")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<SuccessResponse> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                                          @Valid @RequestBody ChangePasswordDTO dto,
                                                          HttpServletRequest request) {
        String email = userDetails.getUsername();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return userService.changeUserPassword(user, dto, request);
    }
}