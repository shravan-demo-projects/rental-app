package com.rental.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class AvailabilityDTO {

    @NotNull(message = "Start date of availability is required.")
    private LocalDate availableFrom;

    @NotNull(message = "End date of availability is required.")
    private LocalDate availableTo;
    
    

    public AvailabilityDTO(@NotNull(message = "Start date of availability is required.") LocalDate availableFrom,
			@NotNull(message = "End date of availability is required.") LocalDate availableTo) {
		super();
		this.availableFrom = availableFrom;
		this.availableTo = availableTo;
	}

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
