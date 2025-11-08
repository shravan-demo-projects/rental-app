package com.rental.dto;

public class TwoFactorStatusResponse {

    private boolean twoFactorEnabled;
    private int activeRecoveryCodes;

    public TwoFactorStatusResponse() {}

    public TwoFactorStatusResponse(boolean twoFactorEnabled, int activeRecoveryCodes) {
        this.twoFactorEnabled = twoFactorEnabled;
        this.activeRecoveryCodes = activeRecoveryCodes;
    }

    public boolean isTwoFactorEnabled() {
        return twoFactorEnabled;
    }

    public void setTwoFactorEnabled(boolean twoFactorEnabled) {
        this.twoFactorEnabled = twoFactorEnabled;
    }

    public int getActiveRecoveryCodes() {
        return activeRecoveryCodes;
    }

    public void setActiveRecoveryCodes(int activeRecoveryCodes) {
        this.activeRecoveryCodes = activeRecoveryCodes;
    }
}
