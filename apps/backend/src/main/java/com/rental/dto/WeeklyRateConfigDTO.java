//package com.rental.dto;
//
//import jakarta.validation.constraints.*;
//import java.math.BigDecimal;
//
//public class WeeklyRateDTO {
//
//    private Long id;
//
//    @Min(value = 1, message = "Week number must be at least 1")
//    private int week;
//
//    @NotNull(message = "Rate must not be null")
//    @DecimalMin(value = "0.0", inclusive = true, message = "Rate must be a positive amount or zero")
//    @Digits(integer = 6, fraction = 2, message = "Rate must be a valid amount with up to 2 decimal places")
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
//

// src/main/java/com/rental/dto/WeeklyRateConfigDTO.java
package com.rental.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class WeeklyRateConfigDTO {

    private Long id;

    @NotNull @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal baseWeekAmount;

    @NotNull @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal recursiveAmount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getBaseWeekAmount() { return baseWeekAmount; }
    public void setBaseWeekAmount(BigDecimal baseWeekAmount) { this.baseWeekAmount = baseWeekAmount; }
    public BigDecimal getRecursiveAmount() { return recursiveAmount; }
    public void setRecursiveAmount(BigDecimal recursiveAmount) { this.recursiveAmount = recursiveAmount; }
}
