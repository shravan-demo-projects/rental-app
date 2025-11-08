package com.rental.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class NewsletterSubscriptionRequestDto {
    
    @NotBlank(message = "Email can't be blank")
    @Email(message = "Please provide a valid email address")
    private String email;
}
