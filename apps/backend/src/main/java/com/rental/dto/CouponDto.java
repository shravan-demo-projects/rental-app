package com.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
public class CouponDto {
    private String code;
    private Double discountAmount;
    private LocalDate expiryDate;
    
    
    
	public CouponDto(String code, Double discountAmount, LocalDate expiryDate) {
		super();
		this.code = code;
		this.discountAmount = discountAmount;
		this.expiryDate = expiryDate;
	}
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public Double getDiscountAmount() {
		return discountAmount;
	}
	public void setDiscountAmount(Double discountAmount) {
		this.discountAmount = discountAmount;
	}
	public LocalDate getExpiryDate() {
		return expiryDate;
	}
	public void setExpiryDate(LocalDate expiryDate) {
		this.expiryDate = expiryDate;
	}
    
    
}

