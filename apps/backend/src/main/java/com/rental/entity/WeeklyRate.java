package com.rental.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "weekly_rate",
    uniqueConstraints = @UniqueConstraint(columnNames = "week")
)
public class WeeklyRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Min(value = 1, message = "Week number must be at least 1")
    @Column(nullable = false)
    private int week;

    @NotNull(message = "Rate must not be null")
    @DecimalMin(value = "0.0", inclusive = true, message = "Rate must be a positive amount or zero")
    @Digits(integer = 6, fraction = 2, message = "Rate must be a valid amount with up to 2 decimal places")
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal rate;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public int getWeek() {
		return week;
	}

	public void setWeek(int week) {
		this.week = week;
	}

	public BigDecimal getRate() {
		return rate;
	}

	public void setRate(BigDecimal rate) {
		this.rate = rate;
	}
    
    
}
