package com.rental.dto;

public class AcceptInviteRequest {
    private String token;
    private String password;

    public AcceptInviteRequest() {}

    public String getToken() { return token; }
    public String getPassword() { return password; }

    public void setToken(String token) { this.token = token; }
    public void setPassword(String password) { this.password = password; }
}
