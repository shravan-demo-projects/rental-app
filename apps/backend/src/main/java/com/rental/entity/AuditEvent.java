package com.rental.entity;

import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_events",
        indexes = {
          @Index(name = "idx_audit_time", columnList = "occurredAt"),
          @Index(name = "idx_audit_actor", columnList = "actorEmail"),
          @Index(name = "idx_audit_action", columnList = "actionType"),
          @Index(name = "idx_audit_status", columnList = "status")
        })
public class AuditEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private LocalDateTime occurredAt;

    @Column(length = 255)
    private String actorEmail;

    @Column(length = 255)
    private String actorDisplay;     
    @Column(length = 255)
    private String actorRolesCsv;      

    @Enumerated(EnumType.STRING)
    @NotNull
    private AuditAction actionType;

    @Enumerated(EnumType.STRING)
    @NotNull
    private AuditStatus status;

    @Column(length = 1024)
    private String details;             

    @Column(length = 64)
    private String ipAddress;

    @Column(length = 255)
    private String location;           

    @Column(length = 512)
    private String userAgent;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }

    public String getActorEmail() { return actorEmail; }
    public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }

    public String getActorDisplay() { return actorDisplay; }
    public void setActorDisplay(String actorDisplay) { this.actorDisplay = actorDisplay; }

    public String getActorRolesCsv() { return actorRolesCsv; }
    public void setActorRolesCsv(String actorRolesCsv) { this.actorRolesCsv = actorRolesCsv; }

    public AuditAction getActionType() { return actionType; }
    public void setActionType(AuditAction actionType) { this.actionType = actionType; }

    public AuditStatus getStatus() { return status; }
    public void setStatus(AuditStatus status) { this.status = status; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
}
