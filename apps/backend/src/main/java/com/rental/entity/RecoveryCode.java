package com.rental.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Recovery codes are one-time backup codes to log in
 * if the user loses their authenticator device.
 *
 * We store only the BCrypt hash, never the raw code.
 */
@Entity
@Table(name = "recovery_codes")
public class RecoveryCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * BCrypt hash of the code. The user sees the plain version ONCE
     * right after 2FA is confirmed. After that we never return the
     * plain code again.
     */
    @Column(name = "code_hash", nullable = false, length = 200)
    private String codeHash;

    @Column(name = "used", nullable = false)
    private boolean used = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public User getUser() { return user; }

    public void setUser(User user) { this.user = user; }

    public String getCodeHash() { return codeHash; }

    public void setCodeHash(String codeHash) { this.codeHash = codeHash; }

    public boolean isUsed() { return used; }

    public void setUsed(boolean used) { this.used = used; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
