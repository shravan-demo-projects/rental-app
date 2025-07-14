package com.rental.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public class CostManagementDTO {

    private Long id;

    @NotBlank(message = "Category must not be blank")
    private String category;

    @Min(value = 0, message = "Security deposit must be non-negative")
    private BigDecimal securityDeposit;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public BigDecimal getSecurityDeposit() {
		return securityDeposit;
	}

	public void setSecurityDeposit(BigDecimal securityDeposit) {
		this.securityDeposit = securityDeposit;
	}
}
