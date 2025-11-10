package com.rental.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class BulkAssignRolesRequest {
    @NotEmpty(message = "User IDs list is required")
    private List<Long> userIds;

    @NotEmpty(message = "At least one role name is required")
    private List<String> roleNames;

	public List<Long> getUserIds() {
		return userIds;
	}

	public void setUserIds(List<Long> userIds) {
		this.userIds = userIds;
	}

	public List<String> getRoleNames() {
		return roleNames;
	}

	public void setRoleNames(List<String> roleNames) {
		this.roleNames = roleNames;
	}
    
    
}
