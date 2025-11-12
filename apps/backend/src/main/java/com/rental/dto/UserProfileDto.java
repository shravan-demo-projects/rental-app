package com.rental.dto;

import com.rental.entity.AppRole;
import com.rental.entity.Permission;
import com.rental.entity.Role;
import com.rental.entity.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UserProfileDto {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private boolean verified;

    // Legacy enum roles (USER, ADMIN, SUPER_ADMIN etc)
    private Set<Role> roles;

    // Dynamic RBAC roles with permissions (from sec_user_roles / sec_roles / sec_permissions)
    private List<RoleDto> dynRoles;

    private String imageUrl;

    public UserProfileDto() {
    }

    public UserProfileDto(Long id,
                          String firstName,
                          String lastName,
                          String email,
                          boolean verified,
                          Set<Role> roles,
                          String imageUrl) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.verified = verified;
        this.roles = roles;
        this.imageUrl = imageUrl;
    }

    /**
     * Build full profile (including dynamic roles + permissions) from User entity.
     * No hardcoding. Everything is derived from mapped AppRole + Permission.
     */
    public UserProfileDto(User user) {
        this(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.isVerified(),
            user.getRoles(),
            user.getImageUrl()
        );

        // Map dynamic roles (sec_user_roles -> AppRole) to RoleDto
        if (user.getDynRoles() != null && !user.getDynRoles().isEmpty()) {
            this.dynRoles = user.getDynRoles().stream()
                    .map(this::mapAppRoleToDto)
                    .collect(Collectors.toList());
        } else {
            this.dynRoles = new ArrayList<>();
        }
    }

    private RoleDto mapAppRoleToDto(AppRole role) {
        List<PermissionDto> permDtos = new ArrayList<>();
        if (role.getPermissions() != null && !role.getPermissions().isEmpty()) {
            permDtos = role.getPermissions().stream()
                    .map(this::mapPermissionToDto)
                    .collect(Collectors.toList());
        }
        return new RoleDto(
                role.getId(),
                role.getName(),
                role.getDescription(),
                permDtos
        );
    }

    private PermissionDto mapPermissionToDto(Permission p) {
        return new PermissionDto(
                p.getId(),
                p.getName(),
                p.getDescription()
        );
    }

    // -------- getters & setters --------

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getFirstName() { return firstName; }

    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }

    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public boolean isVerified() { return verified; }

    public void setVerified(boolean verified) { this.verified = verified; }

    public Set<Role> getRoles() { return roles; }

    public void setRoles(Set<Role> roles) { this.roles = roles; }

    public String getImageUrl() { return imageUrl; }

    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public List<RoleDto> getDynRoles() { return dynRoles; }

    public void setDynRoles(List<RoleDto> dynRoles) { this.dynRoles = dynRoles; }
}


//============Updated UserProfileDto with the dynamic roles==========

//package com.rental.dto;
//
//import java.util.Set;
//import com.rental.entity.Role;
//
//public class UserProfileDto {
//    private Long id;
//    private String firstName;
//    private String lastName;
//    private String email;
//    private boolean verified;
//    private Set<Role> roles;
//    private String imageUrl;
//
//    public UserProfileDto() {}
//    public UserProfileDto(Long id, String firstName, String lastName, String email, boolean verified, Set<Role> roles, String imageUrl) {
//        this.id = id; this.firstName = firstName; this.lastName = lastName; this.email = email; this.verified = verified; this.roles = roles; this.imageUrl = imageUrl;
//    }
//    public String getImageUrl() { return imageUrl; } public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
//    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
//    public String getFirstName() { return firstName; } public void setFirstName(String firstName) { this.firstName = firstName; }
//    public String getLastName() { return lastName; } public void setLastName(String lastName) { this.lastName = lastName; }
//    public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
//    public boolean isVerified() { return verified; } public void setVerified(boolean verified) { this.verified = verified; }
//    public Set<Role> getRoles() { return roles; } public void setRoles(Set<Role> roles) { this.roles = roles; }
//}