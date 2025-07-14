//package com.rental.dto;
//
//import jakarta.validation.constraints.NotBlank;
//
//public class BusinessHourDTO {
//	
//    @NotBlank(message = "Day is required")
//    private String day;
//
//    @NotBlank(message = "Open time is required")
//    private String openTime;
//
//    @NotBlank(message = "Close time is required")
//    private String closeTime;
//
//	public String getDay() {
//		return day;
//	}
//
//	public void setDay(String day) {
//		this.day = day;
//	}
//
//	public String getOpenTime() {
//		return openTime;
//	}
//
//	public void setOpenTime(String openTime) {
//		this.openTime = openTime;
//	}
//
//	public String getCloseTime() {
//		return closeTime;
//	}
//
//	public void setCloseTime(String closeTime) {
//		this.closeTime = closeTime;
//	}
//
//   
//}

//==================

package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern; // Import Pattern

public class BusinessHourDTO {

    @NotBlank(message = "Day is required")
    // New: Validate that the day is one of the 7 days of the week (case-insensitive for robustness)
    @Pattern(regexp = "(?i)^(monday|tuesday|wednesday|thursday|friday|saturday|sunday)$",
             message = "Day must be a valid day of the week (e.g., Monday, Tuesday, ...)")
    private String day;

    @NotBlank(message = "Open time is required")
    @Pattern(regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$", message = "Open time must be in HH:MM format (24-hour).")
    private String openTime;

    @NotBlank(message = "Close time is required")
    @Pattern(regexp = "^([01]\\d|2[00-3]):([0-5]\\d)$", message = "Close time must be in HH:MM format (24-hour).")
    private String closeTime;

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public String getOpenTime() {
        return openTime;
    }

    public void setOpenTime(String openTime) {
        this.openTime = openTime;
    }

    public String getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(String closeTime) {
        this.closeTime = closeTime;
    }
}
