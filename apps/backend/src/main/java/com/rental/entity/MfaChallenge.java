package com.rental.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * This is created after successful password validation IF 2FA is enabled.
 * The frontend gets challengeToken and then must call /verify-mfa with either:
 * - TOTP code from authenticator app
 * - OR a recovery code
 *
 * We expire and consume this record so it can't be replayed.
 */
@Entity
@Table(name = "mfa_challenge")
public class MfaChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // random UUID returned to client
    @Column(name = "challenge_token", unique = true, nullable = false, length = 100)
    private String challengeToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "consumed", nullable = false)
    private boolean consumed = false;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    public Long getId() {
        return id;
    }

    public String getChallengeToken() {
        return challengeToken;
    }

    public void setChallengeToken(String challengeToken) {
        this.challengeToken = challengeToken;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) { this.user = user; }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public boolean isConsumed() {
        return consumed;
    }

    public void setConsumed(boolean consumed) { this.consumed = consumed; }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
}
