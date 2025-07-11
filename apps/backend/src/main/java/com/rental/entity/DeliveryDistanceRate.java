package com.rental.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "delivery_distance_rate",
    uniqueConstraints = @UniqueConstraint(columnNames = "maxMiles")
)
public class DeliveryDistanceRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Min(value = 1, message = "Maximum miles must be at least 1")
    @Column(nullable = false)
    private int maxMiles;

    @DecimalMin(value = "0.0", inclusive = true, message = "Charge must be a positive amount or zero")
    @Digits(integer = 6, fraction = 2, message = "Charge must be a valid amount with up to 2 decimal places")
    @Column(nullable = false, precision = 8, scale = 2)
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
