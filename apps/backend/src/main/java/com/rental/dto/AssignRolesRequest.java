package com.rental.dto;

import java.util.List;

public class AssignRolesRequest {
    private List<Long> userIds; 
    private List<String> roleNames;

    public AssignRolesRequest() {}

    public List<Long> getUserIds() { return userIds; }
    public List<String> getRoleNames() { return roleNames; }

    public void setUserIds(List<Long> userIds) { this.userIds = userIds; }
    public void setRoleNames(List<String> roleNames) { this.roleNames = roleNames; }
}
