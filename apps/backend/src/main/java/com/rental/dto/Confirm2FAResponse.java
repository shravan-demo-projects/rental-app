package com.rental.dto;

import java.util.List;

/**
 * After successful confirmation we:
 * - permanently enable 2FA
 * - generate recovery codes and return them ONCE
 */
public class Confirm2FAResponse {

    private String message;
    private List<String> recoveryCodes;

    public Confirm2FAResponse() {}

    public Confirm2FAResponse(String message, List<String> recoveryCodes) {
        this.message = message;
        this.recoveryCodes = recoveryCodes;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<String> getRecoveryCodes() { return recoveryCodes; }
    public void setRecoveryCodes(List<String> recoveryCodes) { this.recoveryCodes = recoveryCodes; }
}
