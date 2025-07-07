package com.rental.dto;

import java.time.LocalDate;

public class UnavailabilityDTO {
	
	    private LocalDate unavailableFrom;
	  
	    private LocalDate unavailableTo;
	    
	    

		public UnavailabilityDTO(LocalDate unavailableFrom, LocalDate unavailableTo) {
			super();
			this.unavailableFrom = unavailableFrom;
			this.unavailableTo = unavailableTo;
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
}
