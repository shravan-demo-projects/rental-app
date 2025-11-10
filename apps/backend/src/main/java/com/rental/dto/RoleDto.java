package com.rental.dto;

import java.util.List;

public class RoleDto {
    private Long id;
    private String name;
    private String description;
    private List<PermissionDto> permissions;

    public RoleDto() {}
    public RoleDto(Long id, String name, String description, List<PermissionDto> permissions) {
        this.id = id; this.name = name; this.description = description; this.permissions = permissions;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<PermissionDto> getPermissions() { return permissions; }

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setPermissions(List<PermissionDto> permissions) { this.permissions = permissions; }
}
