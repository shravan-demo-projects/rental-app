package com.rental.controller;

import com.rental.dto.AssignRolesRequest;
import com.rental.dto.CreateRoleRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.UpdateRolePermissionsRequest;
import com.rental.entity.AppRole;
import com.rental.entity.User;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import com.rental.repository.AppRoleRepository;
import com.rental.repository.PermissionRepository;
import com.rental.repository.UserRepository;
import com.rental.service.RbacService;
import com.rental.util.AuditLogger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger; 
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/rbac")
@PreAuthorize("isAuthenticated()")
public class RbacAdminController {

    private static final Logger log = LoggerFactory.getLogger(RbacAdminController.class);

    @Autowired private RbacService rbacService;
    @Autowired private AppRoleRepository roleRepo;
    @Autowired private PermissionRepository permRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private AuditLogger auditLogger;


    private User getCurrentUser() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) return null;
            String email = auth.getName();
            return userRepo.findByEmail(email).orElse(null);
        } catch (Exception e) {
            log.warn("RBAC[getCurrentUser] failed: {}", e.getMessage());
            return null;
        }
    }

    @PostMapping("/permissions")
    @PreAuthorize("@rbac.has('PERMISSIONS_CREATE')")
    public ResponseEntity<?> createPermission(@RequestParam String name,
                                              @RequestParam(required = false) String description,
                                              HttpServletRequest request) {
        final User actor = getCurrentUser();
        final String nm = name == null ? null : name.trim();
        final String desc = description == null ? null : description.trim();
        log.info("RBAC[createPermission] name='{}' desc.len={}", nm, desc == null ? 0 : desc.length());

        try {
            rbacService.createPermission(nm, desc);
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_PERMISSION_CREATE,
                    AuditStatus.SUCCESS,
                    "Created/updated permission: " + nm,
                    request);
            log.debug("RBAC[createPermission] done name='{}'", nm);
            return ResponseBuilder.build(HttpStatus.CREATED, "Permission created", null);
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_PERMISSION_CREATE,
                    AuditStatus.DENIED,
                    "Permission create failed: " + e.getMessage(),
                    request);
            throw e;
        }
    }

    @PostMapping("/roles")
    @PreAuthorize("@rbac.has('ROLES_CREATE')")
    public ResponseEntity<?> createRole(@RequestBody CreateRoleRequest req,
                                        HttpServletRequest request) {
        final User actor = getCurrentUser();
        final String roleName = req == null ? null :
                (req.getName() == null ? null : req.getName().trim());
        final String desc = req == null ? null :
                (req.getDescription() == null ? null : req.getDescription().trim());
        final List<String> permNames = req == null ? List.of() :
                (req.getPermissionNames() == null ? List.of() :
                        req.getPermissionNames().stream()
                                .filter(Objects::nonNull)
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .toList());

        log.info("RBAC[createRole] name='{}' desc.len={} perms.count={}",
                roleName, desc == null ? 0 : desc.length(), permNames.size());

        try {
            rbacService.createRole(roleName, desc, permNames);
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_CREATE,
                    AuditStatus.SUCCESS,
                    "Created/updated role: " + roleName,
                    request);
            log.debug("RBAC[createRole] saved name='{}'", roleName);
            return ResponseBuilder.build(HttpStatus.CREATED, "Role created/updated", null);
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_CREATE,
                    AuditStatus.DENIED,
                    "Role create/update failed: " + e.getMessage(),
                    request);
            throw e;
        }
    }

    @PostMapping("/roles/permissions/grant")
    @PreAuthorize("@rbac.has('ROLE_PERMS_GRANT')")
    public ResponseEntity<?> grant(@RequestBody UpdateRolePermissionsRequest req,
                                   HttpServletRequest request) {
        final User actor = getCurrentUser();
        final String roleName = req == null ? null :
                (req.getRoleName() == null ? null : req.getRoleName().trim());
        final List<String> add = req == null ? List.of() :
                (req.getAddPermissions() == null ? List.of() :
                        req.getAddPermissions().stream()
                                .filter(Objects::nonNull)
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .toList());

        log.info("RBAC[grant] role='{}' add.count={}", roleName, add.size());

        try {
            rbacService.grantPermissionsToRole(roleName, add);
            var role = roleRepo.findByName(roleName).orElseThrow();
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_PERMISSIONS_GRANT,
                    AuditStatus.SUCCESS,
                    "Granted permissions " + add + " to role " + roleName,
                    request);

            log.debug("RBAC[grant] role='{}' now.perms={}",
                    roleName, role.getPermissions() == null ? 0 : role.getPermissions().size());
            return ResponseBuilder.ok("Permissions granted", role);
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_PERMISSIONS_GRANT,
                    AuditStatus.DENIED,
                    "Grant permissions failed for role " + roleName + ": " + e.getMessage(),
                    request);
            throw e;
        }
    }

    @PostMapping("/roles/permissions/revoke")
    @PreAuthorize("@rbac.has('ROLE_PERMS_REVOKE')")
    public ResponseEntity<?> revoke(@RequestBody UpdateRolePermissionsRequest req,
                                    HttpServletRequest request) {
        final User actor = getCurrentUser();
        final String roleName = req == null ? null :
                (req.getRoleName() == null ? null : req.getRoleName().trim());
        final List<String> rem = req == null ? List.of() :
                (req.getRemovePermissions() == null ? List.of() :
                        req.getRemovePermissions().stream()
                                .filter(Objects::nonNull)
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .toList());

        log.info("RBAC[revoke] role='{}' remove.count={}", roleName, rem.size());

        try {
            rbacService.revokePermissionsFromRole(roleName, rem);
            var role = roleRepo.findByName(roleName).orElseThrow();
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_PERMISSIONS_REVOKE,
                    AuditStatus.SUCCESS,
                    "Revoked permissions " + rem + " from role " + roleName,
                    request);

            log.debug("RBAC[revoke] role='{}' now.perms={}",
                    roleName, role.getPermissions() == null ? 0 : role.getPermissions().size());
            return ResponseBuilder.ok("Permissions revoked", role);
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ROLE_PERMISSIONS_REVOKE,
                    AuditStatus.DENIED,
                    "Revoke permissions failed for role " + roleName + ": " + e.getMessage(),
                    request);
            throw e;
        }
    }

    @PostMapping("/assign")
    @PreAuthorize("@rbac.has('USERS_ASSIGN_ROLES')")
    public ResponseEntity<?> assignToUsers(@RequestBody AssignRolesRequest req,
                                           HttpServletRequest request) {
        final User actor = getCurrentUser();
        try {
            var unverified = userRepo.findAllById(req.getUserIds()).stream()
                    .filter(u -> !u.isVerified())
                    .map(User::getEmail)
                    .toList();
            if (!unverified.isEmpty()) {
                auditLogger.logForUser(actor,
                        AuditAction.RBAC_ASSIGN_ROLES,
                        AuditStatus.DENIED,
                        "Tried assigning roles to unverified users: " + unverified,
                        request);
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "These users haven’t verified yet: " + String.join(", ", unverified)
                );
            }

            rbacService.assignRolesToUsers(req.getUserIds(), req.getRoleNames());

            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ASSIGN_ROLES,
                    AuditStatus.SUCCESS,
                    "Assigned roles " + req.getRoleNames() + " to users " + req.getUserIds(),
                    request);

            return ResponseBuilder.ok("Roles assigned to users", null);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_ASSIGN_ROLES,
                    AuditStatus.DENIED,
                    "Assign roles failed: " + e.getMessage(),
                    request);
            throw e;
        }
    }

    @GetMapping("/roles")
    @PreAuthorize("@rbac.has('ROLES_VIEW')")
    public ResponseEntity<?> listRoles(HttpServletRequest request) {
        final User actor = getCurrentUser();
        log.debug("RBAC[listRoles] fetching roles");
        var list = roleRepo.findAll();
        log.info("RBAC[listRoles] count={}", list.size());

        auditLogger.logForUser(actor,
                AuditAction.RBAC_LIST_ROLES,
                AuditStatus.SUCCESS,
                "Listed roles, count=" + list.size(),
                request);

        return ResponseBuilder.ok("ok", list);
    }


    @GetMapping("/permissions")
    @PreAuthorize("@rbac.has('PERMISSIONS_VIEW')")
    public ResponseEntity<?> listPermissions(HttpServletRequest request) {
        final User actor = getCurrentUser();
        log.debug("RBAC[listPermissions] fetching permissions");
        var list = permRepo.findAll();
        log.info("RBAC[listPermissions] count={}", list.size());

        auditLogger.logForUser(actor,
                AuditAction.RBAC_LIST_PERMISSIONS,
                AuditStatus.SUCCESS,
                "Listed permissions, count=" + list.size(),
                request);

        return ResponseBuilder.ok("ok", list);
    }

    @GetMapping("/users")
    @PreAuthorize("@rbac.has('USERS_VIEW')")
    public ResponseEntity<?> listUsers(@RequestParam(name = "q", required = false) String q,
                                       HttpServletRequest request) {
        final User actor = getCurrentUser();
        final String needle = q == null ? null : q.trim().toLowerCase();
        log.info("RBAC[listUsers] q='{}'", needle);

        var all = userRepo.findAll();
        log.debug("RBAC[listUsers] total.users={}", all.size());

        var out = all.stream()
                .filter(u -> {
                    if (needle == null || needle.isBlank()) return true;
                    return (u.getEmail() != null && u.getEmail().toLowerCase().contains(needle)) ||
                           (u.getFirstName() != null && u.getFirstName().toLowerCase().contains(needle)) ||
                           (u.getLastName() != null && u.getLastName().toLowerCase().contains(needle));
                })
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("email", u.getEmail());
                    m.put("firstName", u.getFirstName());
                    m.put("lastName", u.getLastName());
                    m.put("verified", u.isVerified());
                    m.put("roles", u.getDynRoles()
                            .stream()
                            .map(AppRole::getName)
                            .collect(Collectors.toList()));
                    m.put("status", u.isVerified() ? "ACTIVE" : "INVITED");
                    return m;
                })
                .collect(Collectors.toList());

        log.info("RBAC[listUsers] returned.count={}", out.size());

        auditLogger.logForUser(actor,
                AuditAction.RBAC_LIST_USERS,
                AuditStatus.SUCCESS,
                "Listed RBAC users",
                request);

        return ResponseBuilder.ok("ok", out);
    }

    @PutMapping("/users/{id}/roles")
    @PreAuthorize("@rbac.has('USERS_ASSIGN_ROLES')")
    public ResponseEntity<?> updateUserRoles(@PathVariable Long id,
                                             @RequestBody Map<String, Object> body,
                                             HttpServletRequest request) {
        final User actor = getCurrentUser();
        @SuppressWarnings("unchecked")
        var roles = (List<String>) body.getOrDefault("roles", List.of());

        try {
            var user = userRepo.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

            if (!user.isVerified()) {
                auditLogger.logForUser(actor,
                        AuditAction.RBAC_UPDATE_USER_ROLES,
                        AuditStatus.DENIED,
                        "Tried to edit roles for unverified user id=" + id,
                        request);

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "User has not accepted the invitation yet. You can edit roles after they verify."
                );
            }

            rbacService.setRolesForUser(id, roles);

            auditLogger.logForUser(actor,
                    AuditAction.RBAC_UPDATE_USER_ROLES,
                    AuditStatus.SUCCESS,
                    "Updated roles for userId=" + id + " -> " + roles,
                    request);

            return ResponseBuilder.ok("Roles updated", Map.of("userId", id, "roles", roles));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            auditLogger.logForUser(actor,
                    AuditAction.RBAC_UPDATE_USER_ROLES,
                    AuditStatus.DENIED,
                    "Update roles failed for userId=" + id + ": " + e.getMessage(),
                    request);
            throw e;
        }
    }
}
