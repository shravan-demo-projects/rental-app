package com.rental.controller;

import com.rental.dto.AuditSearchRequest;
import com.rental.entity.AuditEvent;
import com.rental.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.PrintWriter;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/audit")
public class AuditController {

    private static final Logger logger = LoggerFactory.getLogger(AuditController.class);

    @Autowired
    private AuditService auditService;

    /**
     * JSON listing endpoint used by the Admin UI.
     * Supports:
     * - from / to (ISO timestamps, with or without Z/offset)
     * - actor (email or display)
     * - action (enum)
     * - status (enum)
     * - page / size
     */
    @GetMapping
    public ResponseEntity<?> list(
            AuditSearchRequest req,
            HttpServletRequest httpReq,
            HttpServletResponse httpResp,
            @RequestParam(value = "from", required = false) String rawFrom,
            @RequestParam(value = "to", required = false) String rawTo
    ) {
        logger.debug("AUDIT list called remote={} qs={} rawFrom={} rawTo={} page={} size={}",
                httpReq.getRemoteAddr(),
                httpReq.getQueryString(),
                rawFrom,
                rawTo,
                req.getPage(),
                req.getSize()
        );

        if (rawFrom != null && !rawFrom.isBlank()) {
            LocalDateTime parsed = parseIsoToLocalDateTime(rawFrom);
            if (parsed != null) {
                req.setFrom(parsed);
            }
        }
        if (rawTo != null && !rawTo.isBlank()) {
            LocalDateTime parsed = parseIsoToLocalDateTime(rawTo);
            if (parsed != null) {
                req.setTo(parsed);
            }
        }

        int page = (req.getPage() == null || req.getPage() < 0) ? 0 : req.getPage();
        int size = (req.getSize() == null || req.getSize() <= 0) ? 20 : req.getSize();

        httpResp.setHeader(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0");
        httpResp.setHeader(HttpHeaders.PRAGMA, "no-cache");

        Page<AuditEvent> pageRes = auditService.search(req, PageRequest.of(page, size));

        Map<String, Object> body = new HashMap<>();
        body.put("status", 200);
        body.put("message", "Audit list");
        body.put("data", pageRes);
        body.put("timestamp", OffsetDateTime.now().toString());

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(body);
    }

    /**
     * CSV export endpoint for audit logs.
     *
     * Uses the SAME filters as /audit:
     * - from / to (ISO, with/without Z/offset)
     * - actor
     * - action
     * - status
     *
     * Exports up to 5000 rows for safety.
     */
    @GetMapping(value = "/export.csv", produces = "text/csv")
    public void exportCsv(
            AuditSearchRequest req,
            HttpServletResponse resp,
            @RequestParam(value = "from", required = false) String rawFrom,
            @RequestParam(value = "to", required = false) String rawTo
    ) throws Exception {

        if (rawFrom != null && !rawFrom.isBlank()) {
            LocalDateTime parsed = parseIsoToLocalDateTime(rawFrom);
            if (parsed != null) {
                req.setFrom(parsed);
            }
        }
        if (rawTo != null && !rawTo.isBlank()) {
            LocalDateTime parsed = parseIsoToLocalDateTime(rawTo);
            if (parsed != null) {
                req.setTo(parsed);
            }
        }

        resp.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=audit-export.csv");
        resp.setHeader(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0");
        resp.setHeader(HttpHeaders.PRAGMA, "no-cache");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/csv");

        Page<AuditEvent> page = auditService.search(req, PageRequest.of(0, 5000));

        try (PrintWriter w = resp.getWriter()) {
        	
            w.println("Time,Actor Email,Roles,Action,Status,Details,IP,Location,UserAgent");

            for (AuditEvent ev : page.getContent()) {
                w.printf("%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
                        safe(ev.getOccurredAt() == null ? "" : ev.getOccurredAt().toString()),
                        safe(ev.getActorEmail()),
                        safe(ev.getActorRolesCsv()),
                        safe(ev.getActionType() == null ? "" : ev.getActionType().name()),
                        safe(ev.getStatus() == null ? "" : ev.getStatus().name()),
                        csvSafe(ev.getDetails()),
                        safe(ev.getIpAddress()),
                        safe(ev.getLocation()),
                        csvSafe(ev.getUserAgent())
                );
            }
        }
    }

    /**
     * Parse ISO-8601-like strings into LocalDateTime.
     * Supports:
     * - 2025-11-07T10:00:00
     * - 2025-11-07T10:00:00Z
     * - 2025-11-07T10:00:00+05:30
     *
     * Z/offset values are converted into server's ZoneId.
     */
    private LocalDateTime parseIsoToLocalDateTime(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            if (s.endsWith("Z") || s.contains("+") || s.matches(".*T.*[+-].*")) {
                try {
                    Instant inst = Instant.parse(s);
                    return LocalDateTime.ofInstant(inst, ZoneId.systemDefault());
                } catch (DateTimeParseException ignored) {
                    OffsetDateTime odt = OffsetDateTime.parse(s);
                    return odt.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
                }
            }
            
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e) {
            logger.warn("Failed to parse date string '{}' -> null", s);
            return null;
        }
    }

    /**
     * Safe text for plain CSV fields:
     * - null -> ""
     * - strips newlines
     */
    private String safe(String s) {
        return (s == null)
                ? ""
                : s.replaceAll("[\\r\\n]", " ").trim();
    }

    /**
     * Safe text for CSV fields that may contain commas/quotes:
     * - null -> ""
     * - strips newlines
     * - wraps in quotes if needed
     * - escapes embedded quotes
     */
    private String csvSafe(String s) {
        if (s == null) return "";
        String v = s.replaceAll("[\\r\\n]", " ").trim();
        if (v.contains(",") || v.contains("\"")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
