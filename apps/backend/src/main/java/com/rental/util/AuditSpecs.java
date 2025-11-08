package com.rental.util;

import com.rental.entity.AuditEvent;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

public final class AuditSpecs {
    private AuditSpecs() {}

    public static Specification<AuditEvent> occurredBetween(LocalDateTime from, LocalDateTime to) {
        return (root, q, cb) -> {
            if (from == null && to == null) return cb.conjunction();
            if (from != null && to != null) return cb.between(root.get("occurredAt"), from, to);
            if (from != null) return cb.greaterThanOrEqualTo(root.get("occurredAt"), from);
            return cb.lessThanOrEqualTo(root.get("occurredAt"), to);
        };
    }

    public static Specification<AuditEvent> actorLike(String qStr) {
        return (root, q, cb) -> {
            if (qStr == null || qStr.isBlank()) return cb.conjunction();
            String like = "%" + qStr.trim().toLowerCase() + "%";
            return cb.or(
                cb.like(cb.lower(root.get("actorEmail")), like),
                cb.like(cb.lower(root.get("actorDisplay")), like)
            );
        };
    }

    public static Specification<AuditEvent> actionIs(AuditAction a) {
        return (root, q, cb) -> a == null ? cb.conjunction() : cb.equal(root.get("actionType"), a);
    }

    public static Specification<AuditEvent> statusIs(AuditStatus s) {
        return (root, q, cb) -> s == null ? cb.conjunction() : cb.equal(root.get("status"), s);
    }
}
