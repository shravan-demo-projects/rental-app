package com.rental.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class BarcodeScanRequest {
    @NotBlank
    private String code;

    // optional – for alternate person pickup validation at the store
    private String altFirstName;
    private String altLastName;
    @Email
    private String altEmail;
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public String getAltFirstName() {
		return altFirstName;
	}
	public void setAltFirstName(String altFirstName) {
		this.altFirstName = altFirstName;
	}
	public String getAltLastName() {
		return altLastName;
	}
	public void setAltLastName(String altLastName) {
		this.altLastName = altLastName;
	}
	public String getAltEmail() {
		return altEmail;
	}
	public void setAltEmail(String altEmail) {
		this.altEmail = altEmail;
	}

}
