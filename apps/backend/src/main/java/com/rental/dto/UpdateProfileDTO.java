package com.rental.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.multipart.MultipartFile;

public class UpdateProfileDTO {
	
	    @NotBlank(message = "First name is required")
	    private String firstName;

	    @NotBlank(message = "Last name is required")
	    private String lastName;

	    @Email(message = "Please provide a valid email")
	    private String email;
	    
	    

		public UpdateProfileDTO(@NotBlank(message = "First name is required") String firstName,
				@NotBlank(message = "Last name is required") String lastName,
				@Email(message = "Please provide a valid email") String email) {
			super();
			this.firstName = firstName;
			this.lastName = lastName;
			this.email = email;
		}

		public String getFirstName() {
			return firstName;
		}

		public void setFirstName(String firstName) {
			this.firstName = firstName;
		}

		public String getLastName() {
			return lastName;
		}

		public void setLastName(String lastName) {
			this.lastName = lastName;
		}

		public String getEmail() {
			return email;
		}

		public void setEmail(String email) {
			this.email = email;
		} 

		private MultipartFile displayPicture; // Optional, and for the User's Profile Picture

		public MultipartFile getDisplayPicture() {
			return displayPicture;
		}

		public void setDisplayPicture(MultipartFile displayPicture) {
			this.displayPicture = displayPicture;
		}
}
