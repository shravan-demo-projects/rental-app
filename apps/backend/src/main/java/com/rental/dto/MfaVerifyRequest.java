package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Used in /verify-mfa
 * Client can send either:
 *  - code (6-digit TOTP from authenticator app)
 *  OR
 *  - recoveryCode (one of the backup codes)
 *
 * We still always require the challengeToken (from /signin step).
 */
public class MfaVerifyRequest {

    @NotBlank(message = "challengeToken is required")
    private String challengeToken;

    // optional TOTP code
    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "Code must be a 6-digit number"
    )
    private String code;

    // optional recovery code
    private String recoveryCode;

    public String getChallengeToken() { return challengeToken; }
    public void setChallengeToken(String challengeToken) { this.challengeToken = challengeToken; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getRecoveryCode() { return recoveryCode; }
    public void setRecoveryCode(String recoveryCode) { this.recoveryCode = recoveryCode; }
}
