package com.rental.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
public class DriverUnavailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate unavailableFrom;
    private LocalDate unavailableTo;

    @ManyToOne
    @JsonBackReference
    private Driver driver;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDate getUnavailableFrom() {
		return unavailableFrom;
	}

	public void setUnavailableFrom(LocalDate unavailableFrom) {
		this.unavailableFrom = unavailableFrom;
	}

	public LocalDate getUnavailableTo() {
		return unavailableTo;
	}

	public void setUnavailableTo(LocalDate unavailableTo) {
		this.unavailableTo = unavailableTo;
	}

	public Driver getDriver() {
		return driver;
	}

	public void setDriver(Driver driver) {
		this.driver = driver;
	}
    
}
