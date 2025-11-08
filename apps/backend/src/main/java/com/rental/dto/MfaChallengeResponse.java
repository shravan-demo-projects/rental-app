package com.rental.dto;

/**
 * Sent back after /signin for users who have 2FA enabled.
 */
public class MfaChallengeResponse {

    private boolean requires2FA;
    private Long userId;
    private String challengeToken;
    private String message;

    public MfaChallengeResponse() {}

    public MfaChallengeResponse(boolean requires2FA,
                                Long userId,
                                String challengeToken,
                                String message) {
        this.requires2FA = requires2FA;
        this.userId = userId;
        this.challengeToken = challengeToken;
        this.message = message;
    }

    public boolean isRequires2FA() { return requires2FA; }
    public void setRequires2FA(boolean requires2FA) { this.requires2FA = requires2FA; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getChallengeToken() { return challengeToken; }
    public void setChallengeToken(String challengeToken) { this.challengeToken = challengeToken; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
