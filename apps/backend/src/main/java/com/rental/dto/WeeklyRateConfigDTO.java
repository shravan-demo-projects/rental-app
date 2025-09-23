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
