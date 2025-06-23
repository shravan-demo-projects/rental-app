package com.rental.dto;
import java.time.LocalDate;

public class RentalOrderRequest {
    private Long userId;
    private LocalDate returnDate;
	public Long getUserId() {
		return userId;
	}
	public void setUserId(Long userId) {
		this.userId = userId;
	}
	public LocalDate getReturnDate() {
		return returnDate;
	}
	public void setReturnDate(LocalDate returnDate) {
		this.returnDate = returnDate;
	}    
    
}
