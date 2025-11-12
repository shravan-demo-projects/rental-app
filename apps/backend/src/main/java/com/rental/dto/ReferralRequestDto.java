package com.rental.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO used when a referrer refers another user.
 * Either referredUserId OR referredEmail must be provided (not both null).
 */
@Getter
@Setter
public class ReferralRequestDto {

    // Referred user is not registered yet, identified by email
    @NotBlank
    @Email(message = "Invalid email format")
    private String referredEmail;

    // Optional message, e.g., "Hey, join this app using my referral!"
    private String message;

	public String getReferredEmail() {
		return referredEmail;
	}

	public void setReferredEmail(String referredEmail) {
		this.referredEmail = referredEmail;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
    
    
}
