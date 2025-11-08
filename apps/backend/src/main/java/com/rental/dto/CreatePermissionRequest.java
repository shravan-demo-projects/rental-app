package com.rental.dto;

import jakarta.validation.constraints.NotBlank;

public class CreatePermissionRequest {
    @NotBlank(message = "Permission name is required")
    private String name;       

    private String description; 

	public CreatePermissionRequest() {
		super();
	}

	public CreatePermissionRequest(@NotBlank(message = "Permission name is required") String name, String description) {
		super();
		this.name = name;
		this.description = description;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
    
    
}
