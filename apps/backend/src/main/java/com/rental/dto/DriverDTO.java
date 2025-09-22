package com.rental.dto;

import com.rental.enums.LicenseType;
import com.rental.enums.USState;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public class DriverDTO {
	
	private Long id;

    @NotBlank(message = "First name is required.")
    @Size(max = 50, message = "First name must not exceed 50 characters.")
    private String firstName;

    @NotBlank(message = "Last name is required.")
    @Size(max = 50, message = "Last name must not exceed 50 characters.")
    private String lastName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(
        regexp = "^\\+\\d{1,3}\\s?\\d{6,14}$",
        message = "Phone number must include country code (e.g., +1 9876543210)."
    )
    private String phoneNumber;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Email address is not valid.")
    private String email;

    @NotBlank(message = "City is required.")
    private String city;

    @NotNull(message = "State is required.")
    private USState state;

    @NotBlank(message = "License number is required.")
    @Size(max = 20, message = "License number must not exceed 20 characters.")
    private String licenseNumber;

    @NotNull(message = "License expiry date is required.")
    @Future(message = "License expiry date must be a future date.")
    private LocalDate licenseExpiryDate;

    @NotNull(message = "License type is required.")
    private LicenseType licenseType;

//    @Positive(message = "Vehicle ID must be a positive number.")
//    @NotNull(message = "Vehicle ID is required")
//    private Long vehicleId;
    
    
    @NotBlank(message = "Vehicle ID (VIN) is required")
    @Size(min = 17, max = 17, message = "VIN must be exactly 17 characters long")
    @Pattern(
        regexp = "^[A-HJ-NPR-Z0-9]{17}$",
        message = "VIN must contain only letters (A-H, J-N, P, R-Z) and numbers, no I, O, or Q"
    )
    private String vehicleId;

    @NotNull(message = "Joining date is required.")
    private LocalDate joiningDate;

    private boolean isActive;

    @NotNull(message = "Availability list is required.")
    @Size(min = 1, message = "At least one availability date range must be provided.")
    @Valid
    private List<AvailabilityDTO> availability;
    
    private List<UnavailabilityDTO> unavailabilityDTOs;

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

	public String getVehicleId() {
		return vehicleId;
	}

	public void setVehicleId(String vehicleId) {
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

	public List<AvailabilityDTO> getAvailability() {
		return availability;
	}

	public void setAvailability(List<AvailabilityDTO> availability) {
		this.availability = availability;
	}

	public List<UnavailabilityDTO> getUnavailabilityDTOs() {
		return unavailabilityDTOs;
	}

	public void setUnavailabilityDTOs(List<UnavailabilityDTO> unavailabilityDTOs) {
		this.unavailabilityDTOs = unavailabilityDTOs;
	}

	
}
