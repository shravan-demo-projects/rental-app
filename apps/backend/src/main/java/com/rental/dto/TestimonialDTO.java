package com.rental.dto;

import com.rental.enums.TestimonialStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TestimonialDTO {
    @NotBlank(message = "Quote cannot be empty")
    @Size(min = 10, max = 500, message = "Quote must be between 10 and 500 characters")
    private String quote;

    @NotBlank(message = "Name cannot be empty")
    @Size(min = 2, max = 50, message = "Name must be between 2 and 50 characters")
    private String name;

//  getting data from the token
//    @Email(message = "Please provide a valid email")
//    private String userEmail;

    @NotBlank(message = "Location cannot be empty")
    @Size(min = 2, max = 100, message = "Location must be between 2 and 100 characters")
    private String location;

    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating cannot be more than 5")
    private int rating;

	public String getQuote() {
		return quote;
	}

	public void setQuote(String quote) {
		this.quote = quote;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public int getRating() {
		return rating;
	}

	public void setRating(int rating) {
		this.rating = rating;
	}

//    @NotBlank(message = "Image URL cannot be empty")
//    @Pattern(
//            regexp = "^(https?://.*|/.*\\.(png|jpg|jpeg|gif))$",
//            message = "Image URL must be a valid path or URL (png, jpg, jpeg, gif)"
//    )
//    private String imageUrl;

    // By Default, it's in 'PENDING' status, if User submits form, it has to be in PENDING,
    // if ADMIN submitting in amin portal, it's upto admin about the three status
    //private TestimonialStatus status;

    //private LocalDateTime createdAt;
    
    
}