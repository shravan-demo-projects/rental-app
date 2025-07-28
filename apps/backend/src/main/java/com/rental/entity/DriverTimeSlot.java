package com.rental.entity;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

//package com.rental.entity;

@Entity
@Table(name = "driver_time_slot")
public class DriverTimeSlot {
 @Id
 @GeneratedValue(strategy = GenerationType.IDENTITY)
 private Long id;

 @ManyToOne(fetch = FetchType.LAZY, optional = false)
 @JoinColumn(name = "driver_id")
 private Driver driver;

 @Column(nullable = false)
 private LocalDate date;

 @Column(nullable = false)
 private LocalTime startTime;

 @Column(nullable = false)
 private LocalTime endTime;

 @Column(nullable = false)
 private boolean available = true;

public Long getId() {
	return id;
}

public void setId(Long id) {
	this.id = id;
}

public Driver getDriver() {
	return driver;
}

public void setDriver(Driver driver) {
	this.driver = driver;
}

public LocalDate getDate() {
	return date;
}

public void setDate(LocalDate date) {
	this.date = date;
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

public boolean isAvailable() {
	return available;
}

public void setAvailable(boolean available) {
	this.available = available;
}

 // getters/setters...
}
