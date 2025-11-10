package com.rental.dto;

import java.util.Set;
import com.rental.entity.Role;

public class UserProfileDto {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private boolean verified;
    private Set<Role> roles;
    private String imageUrl;

    public UserProfileDto() {}
    public UserProfileDto(Long id, String firstName, String lastName, String email, boolean verified, Set<Role> roles, String imageUrl) {
        this.id = id; this.firstName = firstName; this.lastName = lastName; this.email = email; this.verified = verified; this.roles = roles; this.imageUrl = imageUrl;
    }
    public String getImageUrl() { return imageUrl; } public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getFirstName() { return firstName; } public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; } public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
    public boolean isVerified() { return verified; } public void setVerified(boolean verified) { this.verified = verified; }
    public Set<Role> getRoles() { return roles; } public void setRoles(Set<Role> roles) { this.roles = roles; }
}