package com.rental.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class AvailabilityDTO {

    @NotNull(message = "Start date of availability is required.")
    private LocalDate availableFrom;

    @NotNull(message = "End date of availability is required.")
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
