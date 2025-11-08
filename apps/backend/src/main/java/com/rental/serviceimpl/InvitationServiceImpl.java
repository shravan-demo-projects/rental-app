package com.rental.serviceimpl;

import com.rental.dto.AcceptInviteRequest;
import com.rental.dto.BulkInviteRow;
import com.rental.dto.BulkInviteRowResult;
import com.rental.dto.BulkInviteRowsRequest;
import com.rental.dto.BulkInviteRowsResponse;
import com.rental.dto.ErrorResponse;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.AppRole;
import com.rental.entity.Invitation;
import com.rental.entity.Role;
import com.rental.entity.User;
import com.rental.globalexception.ResourceNotFoundException;
import com.rental.repository.AppRoleRepository;
import com.rental.repository.InvitationRepository;
import com.rental.repository.UserRepository;
import com.rental.service.EmailService;
import com.rental.service.InvitationService;

import jakarta.transaction.Transactional;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class InvitationServiceImpl implements InvitationService {

    private static final Logger log = LoggerFactory.getLogger(InvitationServiceImpl.class);

    @Autowired private InvitationRepository invitationRepo;
    @Autowired private AppRoleRepository roleRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private EmailService emailService;

    private static final Pattern EMAIL_RE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int DEFAULT_EXPIRE_HOURS = 48;

    @Override
    @Transactional
    public ResponseEntity<?> bulkInviteRows(BulkInviteRowsRequest req, String createdBy) {
        final String creator = createdBy == null ? null : createdBy.trim().toLowerCase();
        final Integer inDefaultHrs = (req == null ? null : req.getDefaultExpiresInHours());
        final int defaultHrs = (inDefaultHrs == null || inDefaultHrs <= 0) ? DEFAULT_EXPIRE_HOURS : inDefaultHrs;

        final List<BulkInviteRow> rows = req == null || req.getRows() == null ? List.of() : req.getRows();
        log.info("INVITE-SVC[bulkInviteRows] creator='{}' rows.count={} defaultExpireHrs={}",
                creator, rows.size(), defaultHrs);

        List<BulkInviteRowResult> results = new ArrayList<>();
        int ok = 0, invalid = 0, duplicate = 0, skipped = 0, errors = 0;

        Set<String> seen = new HashSet<>();

        for (BulkInviteRow r : rows) {
            final String rawEmail = (r == null || r.getEmail() == null) ? "" : r.getEmail().trim();
            final String email = rawEmail;
            final String lower = email.toLowerCase(Locale.ROOT);

            log.debug("INVITE-SVC[row] email='{}' begin", email);

            // EMAIL validation
            if (email.isEmpty() || !EMAIL_RE.matcher(email).matches()) {
                results.add(new BulkInviteRowResult(email, "INVALID_EMAIL", "Invalid/missing email"));
                invalid++;
                log.warn("INVITE-SVC[row] email='{}' INVALID_EMAIL", email);
                continue;
            }

            // duplicate in CSV
            if (!seen.add(lower)) {
                results.add(new BulkInviteRowResult(email, "DUPLICATE", "Duplicate in CSV"));
                duplicate++;
                log.info("INVITE-SVC[row] email='{}' DUPLICATE within CSV", email);
                continue;
            }

            // roles presence + resolve
            List<String> roleNames = (r.getRoleNames() == null ? List.of() : r.getRoleNames());
            if (roleNames.isEmpty()) {
                results.add(new BulkInviteRowResult(email, "NO_ROLES", "No roles supplied"));
                invalid++;
                log.warn("INVITE-SVC[row] email='{}' NO_ROLES", email);
                continue;
            }

            Set<AppRole> roles = new HashSet<>(roleRepo.findAll());
            roles.removeIf(ar -> !roleNames.contains(ar.getName()));
            if (roles.isEmpty()) {
                results.add(new BulkInviteRowResult(email, "NO_VALID_ROLES", "No valid roles matched"));
                invalid++;
                log.warn("INVITE-SVC[row] email='{}' NO_VALID_ROLES requested={}, availableMatched=0", email, roleNames);
                continue;
            }

            // expiry
            final Integer inRowHrs = (r.getExpiresInHours() == null ? null : r.getExpiresInHours());
            final int hrs = (inRowHrs == null || inRowHrs <= 0) ? defaultHrs : inRowHrs;

            try {
                Optional<User> existingOpt = userRepo.findByEmail(email);
                if (existingOpt.isPresent() && existingOpt.get().isVerified()) {
                    results.add(new BulkInviteRowResult(email, "SKIPPED_VERIFIED", "User already verified"));
                    skipped++;
                    log.info("INVITE-SVC[row] email='{}' SKIPPED_VERIFIED", email);
                    continue;
                }

                // upsert user (unverified)
                User user = existingOpt.orElseGet(() -> {
                    User u = new User();
                    u.setEmail(email);
                    u.setVerified(false);
                    // keep enum USER for legacy guards
                    HashSet<Role> base = new HashSet<>();
                    base.add(Role.USER);
                    u.setRoles(base);
                    return u;
                });

                if (r.getFirstName() != null && !r.getFirstName().isBlank()) {
                    user.setFirstName(r.getFirstName().trim());
                }
                if (r.getLastName() != null && !r.getLastName().isBlank()) {
                    user.setLastName(r.getLastName().trim());
                }
                user = userRepo.save(user);

                // idempotent ACTIVE invite: reuse latest ACTIVE else create new
                Invitation inv = invitationRepo
                        .findFirstByEmailAndStatusOrderByCreatedAtDesc(email, Invitation.Status.ACTIVE)
                        .orElseGet(Invitation::new);

                final boolean reused = inv.getId() != null;
                inv.setEmail(email);
                inv.setToken(UUID.randomUUID().toString());
                inv.setExpiresAt(LocalDateTime.now().plusHours(hrs));
                inv.setRoles(roles);
                inv.setCreatedBy(creator);
                inv.setPendingUser(user);
                inv.setStatus(Invitation.Status.ACTIVE);
                invitationRepo.save(inv);

                try {
                    emailService.sendInvitationEmail(
                            email,
                            inv.getToken(),
                            roles.stream().map(AppRole::getName).toList()
                    );
                } catch (Exception mailEx) {
                    log.error("INVITE-SVC[email] send failed email='{}' err={}", email, mailEx.toString(), mailEx);
                }

                results.add(new BulkInviteRowResult(email, "OK", reused ? "Reused active invite" : null));
                ok++;
                log.info("INVITE-SVC[row] email='{}' OK roles={} reusedActiveInvite={}", email, roles.size(), reused);
            } catch (Exception ex) {
                log.error("INVITE-SVC[row] email='{}' ERROR {}", email, ex.toString(), ex);
                results.add(new BulkInviteRowResult(email, "ERROR", "Server error"));
                errors++;
            }
        }

        BulkInviteRowsResponse resp = new BulkInviteRowsResponse();
        resp.setResults(results);
        Map<String, Integer> summary = new LinkedHashMap<>();
        summary.put("total", results.size());
        summary.put("ok", ok);
        summary.put("invalid", invalid);
        summary.put("duplicate", duplicate);
        summary.put("skippedVerified", skipped);
        summary.put("errors", errors);
        resp.setSummary(summary);

        log.info("INVITE-SVC[bulkInviteRows] done creator='{}' summary={}", creator, summary);
        return ResponseBuilder.ok("Processed", resp);
    }

    @Override
    public ResponseEntity<?> resend(Long invitationId) {
        log.info("INVITE-SVC[resend] id={}", invitationId);
        Invitation inv = invitationRepo.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found"));

        if (inv.getStatus() != Invitation.Status.ACTIVE) {
            log.warn("INVITE-SVC[resend] id={} status={} not ACTIVE", invitationId, inv.getStatus());
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invitation is not active", null);
        }
        try {
            emailService.sendInvitationEmail(
                    inv.getEmail(),
                    inv.getToken(),
                    inv.getRoles().stream().map(AppRole::getName).toList()
            );
            log.debug("INVITE-SVC[resend] id={} email sent to '{}'", invitationId, inv.getEmail());
        } catch (Exception e) {
            log.error("INVITE-SVC[resend] id={} email='{}' send failed {}", invitationId, inv.getEmail(), e.toString(), e);
        }
        return ResponseBuilder.ok("Invitation resent", Map.of("invitationId", inv.getId()));
    }

    @Override
    @Transactional
    public ResponseEntity<?> revoke(Long invitationId) {
        log.info("INVITE-SVC[revoke] id={}", invitationId);
        Invitation inv = invitationRepo.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found"));
        inv.setStatus(Invitation.Status.REVOKED);
        invitationRepo.save(inv);
        log.debug("INVITE-SVC[revoke] id={} status=REVOKED", invitationId);
        return ResponseBuilder.ok("Invitation revoked", null);
    }

    @Override
    @Transactional
    public ResponseEntity<?> accept(AcceptInviteRequest req) {
        final String token = (req == null || req.getToken() == null) ? null : req.getToken().trim();
        final String tokenPreview = token == null ? null : (token.length() <= 6 ? token : token.substring(0, 6) + "…");

        log.info("INVITE-SVC[accept] token.prefix='{}'", tokenPreview);

        Invitation inv = invitationRepo.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid invitation token"));

        final boolean inactive = inv.getStatus() != Invitation.Status.ACTIVE;
        final boolean expired = inv.getExpiresAt() != null && inv.getExpiresAt().isBefore(LocalDateTime.now());

        if (inactive || expired) {
            if (expired) {
                inv.setStatus(Invitation.Status.EXPIRED);
                log.warn("INVITE-SVC[accept] token.prefix='{}' expiredAt={}", tokenPreview, inv.getExpiresAt());
            }
            invitationRepo.save(inv);

            ErrorResponse err = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    "Bad Request",
                    "Invitation expired or inactive"
            );
            return new ResponseEntity<>(err, HttpStatus.BAD_REQUEST);
        }

        User user = inv.getPendingUser();
        if (user == null) {
            user = userRepo.findByEmail(inv.getEmail())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found for invite"));
        }

        // set password + verify
        user.setPassword(new BCryptPasswordEncoder().encode(req.getPassword()));
        user.setVerified(true);

        // assign roles from invite (dynRoles)
        int beforeRoles = user.getDynRoles() == null ? 0 : user.getDynRoles().size();
        user.getDynRoles().addAll(inv.getRoles());
        userRepo.save(user);
        int afterRoles = user.getDynRoles() == null ? 0 : user.getDynRoles().size();
        log.debug("INVITE-SVC[accept] userId={} dynRoles.before={} dynRoles.after={}", user.getId(), beforeRoles, afterRoles);

        inv.setStatus(Invitation.Status.USED);
        invitationRepo.save(inv);

        log.info("INVITE-SVC[accept] success email='{}' token.prefix='{}'", user.getEmail(), tokenPreview);
        return ResponseBuilder.ok("Account activated", Map.of("email", user.getEmail()));
    }

}
