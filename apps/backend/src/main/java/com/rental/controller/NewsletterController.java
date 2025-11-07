package com.rental.controller;

import com.rental.dto.NewsletterSubscriptionRequestDto;
import com.rental.dto.SuccessResponse;
import com.rental.service.NewsletterService;
import com.rental.dto.SendNewsletterRequestDto;
import com.rental.dto.UnsubscribeRequestDto;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/newsletter")
public class NewsletterController {

    @Autowired
    private NewsletterService newsletterService;

    @PostMapping("/subscribe")
    public ResponseEntity<SuccessResponse> subscribeToNewsletter(@Valid @RequestBody NewsletterSubscriptionRequestDto requestDto) {
        return newsletterService.subscribe(requestDto);
    }

    @PostMapping("/send")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> sendNewsletter(@Valid @RequestBody SendNewsletterRequestDto requestDto) {
        return newsletterService.sendNewsletter(requestDto);
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<SuccessResponse> unsubscribeFromNewsletter(@Valid @RequestBody UnsubscribeRequestDto requestDto) {
        return newsletterService.unsubscribe(requestDto);
    }
    
}

