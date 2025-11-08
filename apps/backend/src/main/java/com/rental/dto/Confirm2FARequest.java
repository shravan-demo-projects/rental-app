package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Called after scanning the QR with Google/Authy.
 * User types the 6-digit code that their app shows.
 */
public class Confirm2FARequest {

    @NotBlank(message = "Code is required")
    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "Code must be a 6-digit number"
    )
    private String code;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
