package com.rental.serviceimpl;

import com.rental.dto.NewsletterSubscriptionRequestDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.entity.NewsletterSubscriber;
import com.rental.repository.NewsletterSubscriberRepository;
import com.rental.service.EmailService;
import com.rental.service.NewsletterService;
import com.rental.dto.SendNewsletterRequestDto;
import com.rental.dto.UnsubscribeRequestDto;
import com.rental.globalexception.InvalidTokenException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsletterServiceImpl implements NewsletterService {

    @Autowired
    private NewsletterSubscriberRepository newsletterSubscriberRepository;

    @Autowired
    private EmailService emailService;

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> subscribe(NewsletterSubscriptionRequestDto requestDto) { // No change here, but confirms it matches the interface now
        String email = requestDto.getEmail();

        // Check if the email is already subscribed to prevent duplicates
        if (newsletterSubscriberRepository.existsByEmail(email)) {
            // It's better to return a success-like response to not reveal who is subscribed.
            // Alternatively, you could throw an exception and handle it in a @ControllerAdvice
            // to return a 409 Conflict status.
            return ResponseBuilder.build(HttpStatus.OK, "Thank you for your interest in our newsletter!", null);
        }

        // Create and save the new subscriber
        NewsletterSubscriber subscriber = new NewsletterSubscriber();
        subscriber.setEmail(email);
        newsletterSubscriberRepository.save(subscriber);

        // Send a welcome/confirmation email
        sendSubscriptionConfirmationEmail(email);

        return ResponseBuilder.build(HttpStatus.CREATED, "Thank you for subscribing to our newsletter!", null);
    }

    /**
     * Sends a simple confirmation email to the new subscriber.
     * @param toEmail The email address of the new subscriber.
     */
    private void sendSubscriptionConfirmationEmail(String toEmail) {
        try {
            emailService.sendNewsletterSubscriptionConfirmation(toEmail);
        } catch (Exception e) {
            // Log the error but don't fail the subscription process
            System.err.println("Failed to send newsletter confirmation email to " + toEmail + ": " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<SuccessResponse> sendNewsletter(SendNewsletterRequestDto requestDto) {
        List<NewsletterSubscriber> subscribers = newsletterSubscriberRepository.findAll();

        if (subscribers.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.OK, "No subscribers to send newsletter to.", null);
        }

        for (NewsletterSubscriber subscriber : subscribers) {
            try {
                emailService.sendBulkNewsletter(subscriber.getEmail(), requestDto.getSubject(), requestDto.getContent(), subscriber.getUnsubscribeToken());
            } catch (Exception e) {
                // Log error for specific email but continue sending to others
                System.err.println("Failed to send newsletter to " + subscriber.getEmail() + ": " + e.getMessage());
            }
        }

        return ResponseBuilder.build(HttpStatus.OK, "Newsletter sent to " + subscribers.size() + " subscribers.", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> unsubscribe(UnsubscribeRequestDto requestDto) {
        NewsletterSubscriber subscriber = newsletterSubscriberRepository
                .findByUnsubscribeToken(requestDto.getToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired unsubscribe token."));

        newsletterSubscriberRepository.delete(subscriber);

        return ResponseBuilder.build(HttpStatus.OK, "You have been successfully unsubscribed.", null);
    }

}
