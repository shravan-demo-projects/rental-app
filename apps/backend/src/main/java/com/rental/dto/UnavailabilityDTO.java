package com.rental.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public class UnavailabilityDTO {
	
	    private LocalDate unavailableFrom;
	  
	    private LocalDate unavailableTo;

	    private LocalTime unavailableFromTime;
	    
	    private LocalTime unavailableToTime; 

		public UnavailabilityDTO(LocalDate unavailableFrom, LocalDate unavailableTo, LocalTime unavailableFromTime,
				LocalTime unavailableToTime) {
			super();
			this.unavailableFrom = unavailableFrom;
			this.unavailableTo = unavailableTo;
			this.unavailableFromTime = unavailableFromTime;
			this.unavailableToTime = unavailableToTime;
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

		public LocalTime getUnavailableFromTime() {
			return unavailableFromTime;
		}

		public void setUnavailableFromTime(LocalTime unavailableFromTime) {
			this.unavailableFromTime = unavailableFromTime;
		}

		public LocalTime getUnavailableToTime() {
			return unavailableToTime;
		}

		public void setUnavailableToTime(LocalTime unavailableToTime) {
			this.unavailableToTime = unavailableToTime;
		}
}
