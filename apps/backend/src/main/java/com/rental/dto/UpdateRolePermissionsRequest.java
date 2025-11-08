package com.rental.dto;

import java.util.List;

public class UpdateRolePermissionsRequest {
    private String roleName;
    private List<String> addPermissions;
    private List<String> removePermissions;

    public UpdateRolePermissionsRequest() {}

    public String getRoleName() { return roleName; }
    public List<String> getAddPermissions() { return addPermissions; }
    public List<String> getRemovePermissions() { return removePermissions; }

    public void setRoleName(String roleName) { this.roleName = roleName; }
    public void setAddPermissions(List<String> addPermissions) { this.addPermissions = addPermissions; }
    public void setRemovePermissions(List<String> removePermissions) { this.removePermissions = removePermissions; }
}
