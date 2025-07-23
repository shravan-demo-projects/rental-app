//package com.rental.entity;
//
//import jakarta.persistence.*;
//import jakarta.validation.constraints.*;
//import lombok.*;
//import java.math.BigDecimal;
//
//@Entity
//@Table(
//    name = "weekly_rate",
//    uniqueConstraints = @UniqueConstraint(columnNames = "week")
//)
//public class WeeklyRate {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @Min(value = 1, message = "Week number must be at least 1")
//    @Column(nullable = false)
//    private int week;
//
//    @NotNull(message = "Rate must not be null")
//    @DecimalMin(value = "0.0", inclusive = true, message = "Rate must be a positive amount or zero")
//    @Digits(integer = 6, fraction = 2, message = "Rate must be a valid amount with up to 2 decimal places")
//    @Column(nullable = false, precision = 8, scale = 2)
//    private BigDecimal rate;
//
//	public Long getId() {
//		return id;
//	}
//
//	public void setId(Long id) {
//		this.id = id;
//	}
//
//	public int getWeek() {
//		return week;
//	}
//
//	public void setWeek(int week) {
//		this.week = week;
//	}
//
//	public BigDecimal getRate() {
//		return rate;
//	}
//
//	public void setRate(BigDecimal rate) {
//		this.rate = rate;
//	}
//    
//    
//}


// src/main/java/com/rental/entity/WeeklyRateConfig.java
package com.rental.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "weekly_rate_config")
public class WeeklyRateConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal baseWeekAmount;      // price for week 1

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal recursiveAmount;     // increment for each additional week

    // getters/setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getBaseWeekAmount() { return baseWeekAmount; }
    public void setBaseWeekAmount(BigDecimal baseWeekAmount) { this.baseWeekAmount = baseWeekAmount; }
    public BigDecimal getRecursiveAmount() { return recursiveAmount; }
    public void setRecursiveAmount(BigDecimal recursiveAmount) { this.recursiveAmount = recursiveAmount; }
}
