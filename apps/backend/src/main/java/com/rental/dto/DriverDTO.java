package com.rental.dto;

import com.rental.enums.LicenseType;
import com.rental.enums.USState;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

public class DriverDTO {

    private Long id;

    @NotBlank @Size(max = 50)
    private String firstName;

    @NotBlank
    @Size(max = 50)
    private String lastName;

    @NotBlank
    @Pattern(regexp = "^(\\+1)?\\s*\\(?\\d{3}\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{4}$", message = "Invalid phone number")
    private String phoneNumber;

    @NotBlank 
    @Email(message = "Email is Required")
    private String email;

    @NotBlank
    private String city;

    @NotNull
    private USState state;

    @NotBlank
    @Size(max = 20)
    private String licenseNumber;

    @NotNull 
    @Future
    private LocalDate licenseExpiryDate;

    @NotNull
    private LicenseType licenseType;

    @Positive
    private Long vehicleId;

    @NotNull
    private LocalDate joiningDate;

    private boolean isActive;

    private LocalDate createdAt;
    private LocalDate updatedAt;

    @NotNull
    private List<AvailabilityRange> availability;

    
    public static class AvailabilityRange {
        @NotNull
        private LocalDate availableFrom;
        @NotNull
        private LocalDate availableTo;
		public LocalDate getAvailableFrom() {
			return availableFrom;
		}
		public void setAvailableFrom(LocalDate availableFrom) {
			this.availableFrom = availableFrom;
		}
		public LocalDate getAvailableTo() {
			return availableTo;
		}
		public void setAvailableTo(LocalDate availableTo) {
			this.availableTo = availableTo;
		}
        
        
    }


	public Long getId() {
		return id;
	}


	public void setId(Long id) {
		this.id = id;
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


	public String getPhoneNumber() {
		return phoneNumber;
	}


	public void setPhoneNumber(String phoneNumber) {
		this.phoneNumber = phoneNumber;
	}


	public String getEmail() {
		return email;
	}


	public void setEmail(String email) {
		this.email = email;
	}


	public String getCity() {
		return city;
	}


	public void setCity(String city) {
		this.city = city;
	}


	public USState getState() {
		return state;
	}


	public void setState(USState state) {
		this.state = state;
	}


	public String getLicenseNumber() {
		return licenseNumber;
	}


	public void setLicenseNumber(String licenseNumber) {
		this.licenseNumber = licenseNumber;
	}


	public LocalDate getLicenseExpiryDate() {
		return licenseExpiryDate;
	}


	public void setLicenseExpiryDate(LocalDate licenseExpiryDate) {
		this.licenseExpiryDate = licenseExpiryDate;
	}


	public LicenseType getLicenseType() {
		return licenseType;
	}


	public void setLicenseType(LicenseType licenseType) {
		this.licenseType = licenseType;
	}


	public Long getVehicleId() {
		return vehicleId;
	}


	public void setVehicleId(Long vehicleId) {
		this.vehicleId = vehicleId;
	}


	public LocalDate getJoiningDate() {
		return joiningDate;
	}


	public void setJoiningDate(LocalDate joiningDate) {
		this.joiningDate = joiningDate;
	}


	public boolean isActive() {
		return isActive;
	}


	public void setActive(boolean isActive) {
		this.isActive = isActive;
	}


	public LocalDate getCreatedAt() {
		return createdAt;
	}


	public void setCreatedAt(LocalDate createdAt) {
		this.createdAt = createdAt;
	}


	public LocalDate getUpdatedAt() {
		return updatedAt;
	}


	public void setUpdatedAt(LocalDate updatedAt) {
		this.updatedAt = updatedAt;
	}


	public List<AvailabilityRange> getAvailability() {
		return availability;
	}


	public void setAvailability(List<AvailabilityRange> availability) {
		this.availability = availability;
	}
    
    
}
