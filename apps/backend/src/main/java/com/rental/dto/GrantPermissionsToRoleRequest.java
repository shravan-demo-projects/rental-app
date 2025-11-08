package com.rental.dto;

import jakarta.validation.constraints.NotBlank;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class GrantPermissionsToRoleRequest {
    @NotBlank(message = "Role name is required")
    private String roleName;

    @NotEmpty(message = "At least one permission name is required")
    private List<@NotBlank(message = "Permission name cannot be blank") String> permissionNames;

	public String getRoleName() {
		return roleName;
	}

	public void setRoleName(String roleName) {
		this.roleName = roleName;
	}

	public List<String> getPermissionNames() {
		return permissionNames;
	}

	public void setPermissionNames(List<String> permissionNames) {
		this.permissionNames = permissionNames;
	}
    
    
}
