package com.rental.service;

import com.rental.dto.AuditSearchRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.rental.entity.AuditEvent;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;

public interface AuditService {
    Page<AuditEvent> search(AuditSearchRequest req, Pageable pageable);
    
    void log(String actorEmail,
             String actorDisplay,
             String actorRolesCsv,
             AuditAction action,
             AuditStatus status,
             String details,
             String ipAddress,
             String location,
             String userAgent);

}
