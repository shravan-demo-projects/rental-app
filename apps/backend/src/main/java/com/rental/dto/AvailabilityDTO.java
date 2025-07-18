package com.rental.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public class AvailabilityDTO {

    @NotNull(message = "Start date of availability is required.")
    private LocalDate availableFrom;

    @NotNull(message = "End date of availability is required.")
    private LocalDate availableTo;
    
    @NotNull(message = "Start time of availability is required.")
    private LocalTime startTime;

    @NotNull(message = "End time of availability is required.")
    private LocalTime endTime;
    
    

//    public AvailabilityDTO(@NotNull(message = "Start date of availability is required.") LocalDate availableFrom,
//			@NotNull(message = "End date of availability is required.") LocalDate availableTo) {
//		super();
//		this.availableFrom = availableFrom;
//		this.availableTo = availableTo;
//	}
    
    public AvailabilityDTO(@NotNull(message = "Start date of availability is required.") LocalDate availableFrom,
    		@NotNull(message = "End date of availability is required.") LocalDate availableTo,
    		@NotNull(message = "Start time of availability is required.") LocalTime startTime,
    		@NotNull(message = "End time of availability is required.") LocalTime endTime) {
    	super();
    	this.availableFrom = availableFrom;
    	this.availableTo = availableTo;
    	this.startTime = startTime;
    	this.endTime = endTime;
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
	public LocalTime getStartTime() {
		return startTime;
	}

	public void setStartTime(LocalTime startTime) {
		this.startTime = startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public void setEndTime(LocalTime endTime) {
		this.endTime = endTime;
	}
    
}
