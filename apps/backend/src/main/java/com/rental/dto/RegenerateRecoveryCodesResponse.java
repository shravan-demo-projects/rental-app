package com.rental.dto;

import java.util.List;

public class RegenerateRecoveryCodesResponse {

    private String message;
    private List<String> recoveryCodes;

    public RegenerateRecoveryCodesResponse() {}

    public RegenerateRecoveryCodesResponse(String message, List<String> recoveryCodes) {
        this.message = message;
        this.recoveryCodes = recoveryCodes;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getRecoveryCodes() {
        return recoveryCodes;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setRecoveryCodes(List<String> recoveryCodes) {
        this.recoveryCodes = recoveryCodes;
    }
}
