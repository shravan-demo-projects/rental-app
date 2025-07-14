package com.rental.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class DeliveryDistanceRateDTO {

    private Long id;

    @NotNull(message = "Max miles is required.")
    @Min(value = 1, message = "Maximum miles must be at least 1")
    private int maxMiles;

    @NotNull(message = "Charge is required.")
    @DecimalMin(value = "0.0", inclusive = true, message = "Charge must be a positive amount or zero")
    @Digits(integer = 6, fraction = 2, message = "Charge must be a valid amount with up to 2 decimal places")
    private BigDecimal charge;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public int getMaxMiles() {
		return maxMiles;
	}

	public void setMaxMiles(int maxMiles) {
		this.maxMiles = maxMiles;
	}

	public BigDecimal getCharge() {
		return charge;
	}

	public void setCharge(BigDecimal charge) {
		this.charge = charge;
	}
    
    
}
