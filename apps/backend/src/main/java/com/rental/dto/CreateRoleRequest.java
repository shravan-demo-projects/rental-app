package com.rental.dto;

import java.util.List;

public class CreateRoleRequest {
    private String name;
    private String description;
    private List<String> permissionNames;

    public CreateRoleRequest() {}

    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<String> getPermissionNames() { return permissionNames; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setPermissionNames(List<String> permissionNames) { this.permissionNames = permissionNames; }
}
