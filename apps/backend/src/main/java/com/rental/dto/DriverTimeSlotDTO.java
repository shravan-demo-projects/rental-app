package com.rental.dto;

import java.time.LocalDate;
import java.time.LocalTime;

//package com.rental.dto;
public class DriverTimeSlotDTO {
 private LocalDate date;
 private LocalTime startTime;
 private LocalTime endTime;
 
 public DriverTimeSlotDTO(LocalDate date, LocalTime startTime, LocalTime endTime) {
	super();
	this.date = date;
	this.startTime = startTime;
	this.endTime = endTime;
}
// constructor, getters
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
}
