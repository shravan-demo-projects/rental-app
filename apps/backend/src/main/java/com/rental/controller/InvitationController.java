package com.rental.controller;

import com.rental.dto.AcceptInviteRequest;
import com.rental.dto.BulkInviteRowsRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.AppRole;
import com.rental.repository.InvitationRepository;
import com.rental.service.InvitationService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/invitations")
public class InvitationController {

    private static final Logger log = LoggerFactory.getLogger(InvitationController.class);

    @Autowired private InvitationService invitationService;
    @Autowired private InvitationRepository invitationRepository;

    @PostMapping("/bulk-rows")
    @PreAuthorize("hasAnyAuthority('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<?> bulkInviteRows(@RequestBody BulkInviteRowsRequest req,
                                            @RequestHeader("X-Admin-Email") String createdBy) {

        final String creator = createdBy == null ? null : createdBy.trim().toLowerCase();
        final int rowCount = req == null || req.getRows() == null ? 0 : req.getRows().size();

        log.info("INVITE[bulk-rows] start createdBy='{}' rows.count={} defaultExpireHrs={}",
                creator, rowCount,
                (req == null || req.getDefaultExpiresInHours() == null ? null : req.getDefaultExpiresInHours()));

        ResponseEntity<?> resp = invitationService.bulkInviteRows(req, creator);

        log.info("INVITE[bulk-rows] done createdBy='{}'", creator);
        return resp;
    }

    @PostMapping("/{id}/resend")
    @PreAuthorize("hasAnyAuthority('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<?> resend(@PathVariable Long id) {
        log.info("INVITE[resend] id={}", id);
        ResponseEntity<?> resp = invitationService.resend(id);
        log.debug("INVITE[resend] id={} completed", id);
        return resp;
    }

    @PostMapping("/{id}/revoke")
    @PreAuthorize("hasAnyAuthority('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<?> revoke(@PathVariable Long id) {
        log.info("INVITE[revoke] id={}", id);
        ResponseEntity<?> resp = invitationService.revoke(id);
        log.debug("INVITE[revoke] id={} completed", id);
        return resp;
    }

    @PostMapping("/accept")
    public ResponseEntity<?> accept(@RequestBody AcceptInviteRequest req) {
        final String tokenPreview = req == null || req.getToken() == null
                ? null : (req.getToken().length() <= 6 ? req.getToken() : req.getToken().substring(0, 6) + "…");
        log.info("INVITE[accept] token.prefix='{}'", tokenPreview);

        ResponseEntity<?> resp = invitationService.accept(req);

        log.debug("INVITE[accept] done token.prefix='{}'", tokenPreview);
        return resp;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        log.debug("INVITE[health] ok");
        return ResponseBuilder.ok("Invitations controller is up", null);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyAuthority('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<?> list() {
        log.debug("INVITE[list] fetch all");
        var list = invitationRepository.findAll().stream()
                .map(inv -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", inv.getId());
                    m.put("email", inv.getEmail());
                    m.put("roles", inv.getRoles()
                            .stream()
                            .filter(Objects::nonNull)
                            .map(AppRole::getName)
                            .collect(Collectors.toList()));
                    m.put("status", inv.getStatus() != null ? inv.getStatus().name() : null);
                    m.put("createdAt", inv.getCreatedAt());
                    m.put("expiresAt", inv.getExpiresAt());
                    return m;
                })
                .collect(Collectors.toList());
        log.info("INVITE[list] count={}", list.size());
        return ResponseBuilder.ok("ok", list);
    }
}
