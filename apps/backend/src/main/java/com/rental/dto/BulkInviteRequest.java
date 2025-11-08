package com.rental.dto;

import java.util.List;

public class BulkInviteRequest {
    private List<String> emails;
    private List<String> roleNames;
    private Integer expiresInHours; 

    public BulkInviteRequest() {}

    public List<String> getEmails() { return emails; }
    public List<String> getRoleNames() { return roleNames; }
    public Integer getExpiresInHours() { return expiresInHours; }

    public void setEmails(List<String> emails) { this.emails = emails; }
    public void setRoleNames(List<String> roleNames) { this.roleNames = roleNames; }
    public void setExpiresInHours(Integer expiresInHours) { this.expiresInHours = expiresInHours; }
}
