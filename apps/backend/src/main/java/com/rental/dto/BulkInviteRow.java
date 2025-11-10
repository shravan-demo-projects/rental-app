package com.rental.dto;

import java.util.List;

public class BulkInviteRow {
    private String email;
    private String firstName;
    private String lastName;
    private List<String> roleNames;
    private Integer expiresInHours;
	public String getEmail() {
		return email;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public String getFirstName() {
		return firstName;
	}
	public void setFirstName(String firstName) {
		this.firstName = firstName;
	}
	public String getLastName() {
		return lastName;
	}
	public void setLastName(String lastName) {
		this.lastName = lastName;
	}
	public List<String> getRoleNames() {
		return roleNames;
	}
	public void setRoleNames(List<String> roleNames) {
		this.roleNames = roleNames;
	}
	public Integer getExpiresInHours() {
		return expiresInHours;
	}
	public void setExpiresInHours(Integer expiresInHours) {
		this.expiresInHours = expiresInHours;
	}
}
