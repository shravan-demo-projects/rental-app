package com.rental.serviceimpl;

import com.rental.dto.AuditSearchRequest;

import com.rental.entity.AuditEvent;
import com.rental.repository.AuditEventRepository;
import com.rental.service.AuditService;
import com.rental.util.AuditSpecs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditServiceImpl implements AuditService {

    @Autowired
    private AuditEventRepository repo;

    private static final Logger logger = LoggerFactory.getLogger(AuditServiceImpl.class);

    @Override
    public Page<AuditEvent> search(AuditSearchRequest req, Pageable pageable) {
        LocalDateTime from = req.getFrom();
        LocalDateTime to = req.getTo();

        logger.debug("AUDIT search invoked from={} to={} actor={} action={} status={}",
                from, to, req.getActor(), req.getAction(), req.getStatus());

        Specification<AuditEvent> spec = Specification
                .where(AuditSpecs.occurredBetween(from, to))
                .and(AuditSpecs.actorLike(req.getActor()))
                .and(AuditSpecs.actionIs(req.getAction()))
                .and(AuditSpecs.statusIs(req.getStatus()));

        Pageable sorted = pageable == null
                ? PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "occurredAt"))
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                                 Sort.by(Sort.Direction.DESC, "occurredAt"));

        // diagnostic: log match count to help confirm spec works
        try {
            long matches = repo.count(spec);
            logger.debug("AUDIT spec match count={}", matches);
        } catch (Exception ex) {
            logger.warn("AUDIT count(spec) failed: {}", ex.toString());
        }

        return repo.findAll(spec, sorted);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String actorEmail,
                    String actorDisplay,
                    String actorRolesCsv,
                    com.rental.enums.AuditAction action,
                    com.rental.enums.AuditStatus status,
                    String details,
                    String ipAddress,
                    String location,
                    String userAgent) {
        try {
            AuditEvent ev = new AuditEvent();
            ev.setOccurredAt(LocalDateTime.now());
            ev.setActorEmail(actorEmail);
            ev.setActorDisplay(actorDisplay);
            ev.setActorRolesCsv(actorRolesCsv);
            ev.setActionType(action);
            ev.setStatus(status);
            ev.setDetails(details);
            ev.setIpAddress(ipAddress);
            ev.setLocation(location);
            ev.setUserAgent(userAgent);

            AuditEvent saved = repo.save(ev);
            logger.debug("AUDIT saved id={} action={} actor={}", saved.getId(), action, actorEmail);
        } catch (Exception e) {
            logger.error("AUDIT save failed action={} actor={} err={}", action, actorEmail, e.toString(), e);
        }
    }
}