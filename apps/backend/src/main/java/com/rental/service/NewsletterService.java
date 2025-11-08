package com.rental.service;

import com.rental.dto.NewsletterSubscriptionRequestDto;
import com.rental.dto.SendNewsletterRequestDto;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnsubscribeRequestDto;

import org.springframework.http.ResponseEntity;

public interface NewsletterService {
    ResponseEntity<SuccessResponse> subscribe(NewsletterSubscriptionRequestDto requestDto);

    ResponseEntity<SuccessResponse> sendNewsletter(SendNewsletterRequestDto requestDto);

    ResponseEntity<SuccessResponse> unsubscribe(UnsubscribeRequestDto requestDto);
}
