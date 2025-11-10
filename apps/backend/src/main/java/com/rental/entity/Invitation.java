package com.rental.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "sec_invitations",
       indexes = {
           @Index(name = "idx_invite_token", columnList = "token", unique = true),
           @Index(name = "idx_invite_email", columnList = "email")
       })
public class Invitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, unique = true)
    private String token;

    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;
    public enum Status { ACTIVE, USED, EXPIRED, REVOKED }

    @ManyToOne(optional = true)
    @JoinColumn(name = "pending_user_id") 
    private User pendingUser;


    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "sec_invite_roles",
        joinColumns = @JoinColumn(name = "invite_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<AppRole> roles = new HashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    private String createdBy; 

	public Invitation() {
		super();
	}

	public Invitation(Long id, String email, String token, LocalDateTime expiresAt, Status status, User pendingUser,
			Set<AppRole> roles, Instant createdAt, String createdBy) {
		super();
		this.id = id;
		this.email = email;
		this.token = token;
		this.expiresAt = expiresAt;
		this.status = status;
		this.pendingUser = pendingUser;
		this.roles = roles;
		this.createdAt = createdAt;
		this.createdBy = createdBy;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(LocalDateTime expiresAt) {
		this.expiresAt = expiresAt;
	}

	public Status getStatus() {
		return status;
	}

	public void setStatus(Status status) {
		this.status = status;
	}

	public User getPendingUser() {
		return pendingUser;
	}

	public void setPendingUser(User pendingUser) {
		this.pendingUser = pendingUser;
	}

	public Set<AppRole> getRoles() {
		return roles;
	}

	public void setRoles(Set<AppRole> roles) {
		this.roles = roles;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}
    
    
}
