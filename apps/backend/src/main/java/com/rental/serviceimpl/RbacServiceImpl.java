package com.rental.serviceimpl;

import com.rental.entity.AppRole;
import com.rental.entity.Permission;
import com.rental.entity.User;
import com.rental.repository.AppRoleRepository;
import com.rental.repository.PermissionRepository;
import com.rental.repository.UserRepository;
import com.rental.service.RbacService;
import com.rental.globalexception.ResourceNotFoundException;

import jakarta.transaction.Transactional;
import org.slf4j.Logger; 
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service("rbac")
public class RbacServiceImpl implements RbacService {

    private static final Logger log = LoggerFactory.getLogger(RbacServiceImpl.class);

    @Autowired private PermissionRepository permissionRepo;
    @Autowired private AppRoleRepository roleRepo;
    @Autowired private UserRepository userRepo;

    @Override
    public boolean has(String permissionName) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return has(auth, permissionName);
    }

//    @Override
//    public boolean has(Authentication auth, String permissionName) {
//        final String perm = permissionName == null ? null : permissionName.trim();
//        if (auth == null || !auth.isAuthenticated()) {
//            log.debug("RBAC[has] NOT AUTHENTICATED perm='{}'", perm);
//            return false;
//        }
//
//        // Legacy enum ADMIN short-circuit remains for backward compatibility.
//        boolean isEnumAdmin = auth.getAuthorities().stream().anyMatch(a -> "ADMIN".equals(a.getAuthority()));
//        if (isEnumAdmin) {
//            log.trace("RBAC[has] enum ADMIN -> allow perm='{}'", perm);
//            return true;
//        }
//
//        String email = auth.getName();
//        Optional<User> opt = userRepo.findByEmail(email);
//        if (opt.isEmpty()) {
//            log.warn("RBAC[has] user not found email='{}'", email);
//            return false;
//        }
//
//        Set<String> perms = effectivePermissions(opt.get());
//        boolean allowed = perms.contains(perm);
//        log.debug("RBAC[has] user='{}' perm='{}' allowed={}", email, perm, allowed);
//        return allowed;
//    }
    
    @Override
    public boolean has(Authentication auth, String permissionName) {
        final String perm = permissionName == null ? null : permissionName.trim();

        if (auth == null || !auth.isAuthenticated()) {
            log.debug("RBAC[has] not authenticated perm='{}'", perm);
            return false;
        }
        if (perm == null || perm.isEmpty()) {
            log.warn("RBAC[has] called with empty permission name");
            return false;
        }

        String email = auth.getName();
        Optional<User> opt = userRepo.findByEmail(email);
        if (opt.isEmpty()) {
            log.warn("RBAC[has] user not found email='{}' perm='{}'", email, perm);
            return false;
        }

        User user = opt.get();

        // 1) Permissions from dynamic roles (sec_user_roles -> sec_roles -> sec_permissions)
        Set<String> effective = new HashSet<>(effectivePermissions(user));

        // 2) (Optional compatibility) also accept authorities that exactly match permission names
        //    This lets you plug in legacy stuff if some tokens directly carry permission strings.
        auth.getAuthorities().forEach(a -> {
            String name = a.getAuthority();
            if (name != null && !name.isBlank()) {
                effective.add(name.trim());
            }
        });

        boolean allowed = effective.contains(perm);
        log.debug("RBAC[has] user='{}' perm='{}' allowed={} via.effectivePerms={}",
                email, perm, allowed, allowed ? "YES" : "NO");

        return allowed;
    }


    @Override
    public void createPermission(String name, String description) {
        final String nm = name == null ? null : name.trim();
        final String desc = description == null ? null : description.trim();
        log.info("RBAC[createPermission] name='{}'", nm);

        Permission p = permissionRepo.findByName(nm).orElse(new Permission());
        p.setName(nm);
        p.setDescription(desc);
        permissionRepo.save(p);

        log.debug("RBAC[createPermission] saved name='{}'", nm);
    }

    @Override
    @Transactional
    public void createRole(String name, String description, List<String> permissionNames) {
        final String nm = name == null ? null : name.trim();
        final String desc = description == null ? null : description.trim();
        final List<String> permNames = permissionNames == null ? List.of() :
                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[createRole] name='{}' perms.count={}", nm, permNames.size());

        AppRole r = roleRepo.findByName(nm).orElse(new AppRole());
        r.setName(nm);
        r.setDescription(desc);

        if (!permNames.isEmpty()) {
            Set<Permission> perms = new HashSet<>(permissionRepo.findByNameIn(permNames));
            r.setPermissions(perms);
            log.debug("RBAC[createRole] name='{}' set perms={}", nm, perms.size());
        }

        roleRepo.save(r);
        log.debug("RBAC[createRole] saved name='{}'", nm);
    }

    @Override
    @Transactional
    public void grantPermissionsToRole(String roleName, List<String> permissionNames) {
        final String nm = roleName == null ? null : roleName.trim();
        final List<String> permNames = permissionNames == null ? List.of() :
                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[grant] role='{}' add.count={}", nm, permNames.size());

        AppRole role = roleRepo.findByName(nm)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + nm));

        if (permNames.isEmpty()) {
            log.warn("RBAC[grant] role='{}' empty add list, nothing to do", nm);
            return;
        }

        Set<Permission> add = new HashSet<>(permissionRepo.findByNameIn(permNames));
        int before = role.getPermissions() == null ? 0 : role.getPermissions().size();

        role.getPermissions().addAll(add);
        roleRepo.saveAndFlush(role);

        int after = role.getPermissions() == null ? 0 : role.getPermissions().size();
        log.debug("RBAC[grant] role='{}' perms.before={} perms.after={} added={}", nm, before, after, add.size());
    }

    @Override
    @Transactional
    public void revokePermissionsFromRole(String roleName, List<String> permissionNames) {
        final String nm = roleName == null ? null : roleName.trim();
        final List<String> permNames = permissionNames == null ? List.of() :
                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[revoke] role='{}' remove.count={}", nm, permNames.size());

        AppRole role = roleRepo.findByName(nm)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + nm));

        if (permNames.isEmpty()) {
            log.warn("RBAC[revoke] role='{}' empty remove list, nothing to do", nm);
            return;
        }

        int before = role.getPermissions() == null ? 0 : role.getPermissions().size();

        role.getPermissions().removeIf(p -> permNames.contains(p.getName()));
        roleRepo.saveAndFlush(role);

        int after = role.getPermissions() == null ? 0 : role.getPermissions().size();
        log.debug("RBAC[revoke] role='{}' perms.before={} perms.after={} removed.names={}", nm, before, after, permNames);
    }

    @Override
    public Set<String> effectivePermissions(User user) {
        if (user == null) return Set.of();
        Set<String> out = user.getDynRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        log.trace("RBAC[effectivePermissions] userId={} perms.count={}", user.getId(), out.size());
        return out;
    }

    @Override
    @Transactional
    public void assignRolesToUsers(List<Long> userIds, List<String> roleNames) {
        final List<Long> ids = userIds == null ? List.of() : userIds;
        final List<String> rn = roleNames == null ? List.of() :
                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[assignRolesToUsers] userIds.count={} roles.count={}", ids.size(), rn.size());

        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
        List<User> users = ids.isEmpty() ? List.of() : userRepo.findAllById(ids);

        for (User u : users) {
            int before = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
            u.getDynRoles().addAll(roles);
            int after = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
            log.debug("RBAC[assignRolesToUsers] userId={} roles.before={} roles.after={}", u.getId(), before, after);
        }
        if (!users.isEmpty()) userRepo.saveAll(users);
        log.debug("RBAC[assignRolesToUsers] updated users.count={}", users.size());
    }

    @Override
    @Transactional
    public void assignRolesToUser(String email, List<String> roleNames) {
        final String em = email == null ? null : email.trim().toLowerCase();
        final List<String> rn = roleNames == null ? List.of() :
                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[assignRolesToUser] email='{}' roles.count={}", em, rn.size());

        User user = userRepo.findByEmail(em)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + em));
        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
        int before = user.getDynRoles() == null ? 0 : user.getDynRoles().size();

        user.setDynRoles(roles);
        userRepo.save(user);

        int after = user.getDynRoles() == null ? 0 : user.getDynRoles().size();
        log.debug("RBAC[assignRolesToUser] email='{}' roles.before={} roles.after={}", em, before, after);
    }

    @Override
    @Transactional
    public void setRolesForUser(Long userId, List<String> roleNames) {
        final List<String> rn = roleNames == null ? List.of() :
                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();

        log.info("RBAC[setRolesForUser] userId={} roles.count={}", userId, rn.size());

        User u = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
        int before = u.getDynRoles() == null ? 0 : u.getDynRoles().size();

        u.setDynRoles(roles);
        userRepo.save(u);

        int after = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
        log.debug("RBAC[setRolesForUser] userId={} roles.before={} roles.after={}", userId, before, after);
    }
}



//=========Above code is for Rbac and Audit logs==========

//package com.rental.serviceimpl;
//
//import com.rental.entity.AppRole;
//import com.rental.entity.Permission;
//import com.rental.entity.User;
//import com.rental.repository.AppRoleRepository;
//import com.rental.repository.PermissionRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.RbacService;
//import com.rental.globalexception.ResourceNotFoundException;
//
//import jakarta.transaction.Transactional;
//import org.slf4j.Logger; import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.stereotype.Service;
//
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service("rbac")
//public class RbacServiceImpl implements RbacService {
//
//    private static final Logger log = LoggerFactory.getLogger(RbacServiceImpl.class);
//
//    @Autowired private PermissionRepository permissionRepo;
//    @Autowired private AppRoleRepository roleRepo;
//    @Autowired private UserRepository userRepo;
//
//    @Override
//    public boolean has(String permissionName) {
//        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
//        return has(auth, permissionName);
//    }
//
//    @Override
//    public boolean has(Authentication auth, String permissionName) {
//        final String perm = permissionName == null ? null : permissionName.trim();
//        if (auth == null || !auth.isAuthenticated()) {
//            log.debug("RBAC[has] NOT AUTHENTICATED perm='{}'", perm);
//            return false;
//        }
//
//        // Legacy enum ADMIN short-circuit remains
//        boolean isEnumAdmin = auth.getAuthorities().stream().anyMatch(a -> "ADMIN".equals(a.getAuthority()));
//        if (isEnumAdmin) {
//            log.trace("RBAC[has] enum ADMIN -> allow perm='{}'", perm);
//            return true;
//        }
//
//        String email = auth.getName();
//        Optional<User> opt = userRepo.findByEmail(email);
//        if (opt.isEmpty()) {
//            log.warn("RBAC[has] user not found email='{}'", email);
//            return false;
//        }
//
//        Set<String> perms = effectivePermissions(opt.get());
//        boolean allowed = perms.contains(perm);
//        log.debug("RBAC[has] user='{}' perm='{}' allowed={}", email, perm, allowed);
//        return allowed;
//    }
//
//    @Override
//    public void createPermission(String name, String description) {
//        final String nm = name == null ? null : name.trim();
//        final String desc = description == null ? null : description.trim();
//        log.info("RBAC[createPermission] name='{}'", nm);
//
//        Permission p = permissionRepo.findByName(nm).orElse(new Permission());
//        p.setName(nm);
//        p.setDescription(desc);
//        permissionRepo.save(p);
//
//        log.debug("RBAC[createPermission] saved name='{}'", nm);
//    }
//
//    @Override
//    @Transactional
//    public void createRole(String name, String description, List<String> permissionNames) {
//        final String nm = name == null ? null : name.trim();
//        final String desc = description == null ? null : description.trim();
//        final List<String> permNames = permissionNames == null ? List.of() :
//                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[createRole] name='{}' perms.count={}", nm, permNames.size());
//
//        AppRole r = roleRepo.findByName(nm).orElse(new AppRole());
//        r.setName(nm);
//        r.setDescription(desc);
//
//        if (!permNames.isEmpty()) {
//            Set<Permission> perms = new HashSet<>(permissionRepo.findByNameIn(permNames));
//            r.setPermissions(perms);
//            log.debug("RBAC[createRole] name='{}' set perms={}", nm, perms.size());
//        }
//
//        roleRepo.save(r);
//        log.debug("RBAC[createRole] saved name='{}'", nm);
//    }
//
//    @Override @Transactional
//    public void grantPermissionsToRole(String roleName, List<String> permissionNames) {
//        final String nm = roleName == null ? null : roleName.trim();
//        final List<String> permNames = permissionNames == null ? List.of() :
//                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[grant] role='{}' add.count={}", nm, permNames.size());
//
//        AppRole role = roleRepo.findByName(nm)
//                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + nm));
//
//        if (permNames.isEmpty()) {
//            log.warn("RBAC[grant] role='{}' empty add list, nothing to do", nm);
//            return;
//        }
//
//        Set<Permission> add = new HashSet<>(permissionRepo.findByNameIn(permNames));
//        int before = role.getPermissions() == null ? 0 : role.getPermissions().size();
//
//        role.getPermissions().addAll(add);
//        roleRepo.saveAndFlush(role);
//
//        int after = role.getPermissions() == null ? 0 : role.getPermissions().size();
//        log.debug("RBAC[grant] role='{}' perms.before={} perms.after={} added={}", nm, before, after, add.size());
//    }
//
//    @Override @Transactional
//    public void revokePermissionsFromRole(String roleName, List<String> permissionNames) {
//        final String nm = roleName == null ? null : roleName.trim();
//        final List<String> permNames = permissionNames == null ? List.of() :
//                permissionNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[revoke] role='{}' remove.count={}", nm, permNames.size());
//
//        AppRole role = roleRepo.findByName(nm)
//                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + nm));
//
//        if (permNames.isEmpty()) {
//            log.warn("RBAC[revoke] role='{}' empty remove list, nothing to do", nm);
//            return;
//        }
//
//        int before = role.getPermissions() == null ? 0 : role.getPermissions().size();
//
//        role.getPermissions().removeIf(p -> permNames.contains(p.getName()));
//        roleRepo.saveAndFlush(role);
//
//        int after = role.getPermissions() == null ? 0 : role.getPermissions().size();
//        log.debug("RBAC[revoke] role='{}' perms.before={} perms.after={} removed.names={}", nm, before, after, permNames);
//    }
//
//    @Override
//    public Set<String> effectivePermissions(User user) {
//        if (user == null) return Set.of();
//        Set<String> out = user.getDynRoles().stream()
//                .flatMap(r -> r.getPermissions().stream())
//                .map(Permission::getName)
//                .filter(Objects::nonNull)
//                .collect(Collectors.toSet());
//        log.trace("RBAC[effectivePermissions] userId={} perms.count={}", user.getId(), out.size());
//        return out;
//    }
//
//    @Override @Transactional
//    public void assignRolesToUsers(List<Long> userIds, List<String> roleNames) {
//        final List<Long> ids = userIds == null ? List.of() : userIds;
//        final List<String> rn = roleNames == null ? List.of() :
//                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[assignRolesToUsers] userIds.count={} roles.count={}", ids.size(), rn.size());
//
//        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
//        List<User> users = ids.isEmpty() ? List.of() : userRepo.findAllById(ids);
//
//        for (User u : users) {
//            int before = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
//            u.getDynRoles().addAll(roles);
//            int after = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
//            log.debug("RBAC[assignRolesToUsers] userId={} roles.before={} roles.after={}", u.getId(), before, after);
//        }
//        if (!users.isEmpty()) userRepo.saveAll(users);
//        log.debug("RBAC[assignRolesToUsers] updated users.count={}", users.size());
//    }
//
//    @Override @Transactional
//    public void assignRolesToUser(String email, List<String> roleNames) {
//        final String em = email == null ? null : email.trim().toLowerCase();
//        final List<String> rn = roleNames == null ? List.of() :
//                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[assignRolesToUser] email='{}' roles.count={}", em, rn.size());
//
//        User user = userRepo.findByEmail(em)
//                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + em));
//        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
//        int before = user.getDynRoles() == null ? 0 : user.getDynRoles().size();
//
//        user.setDynRoles(roles);
//        userRepo.save(user);
//
//        int after = user.getDynRoles() == null ? 0 : user.getDynRoles().size();
//        log.debug("RBAC[assignRolesToUser] email='{}' roles.before={} roles.after={}", em, before, after);
//    }
//
//    /** replace roles for a single user by id (used by UI PUT /users/{id}/roles) */
//    @Transactional
//    public void setRolesForUser(Long userId, List<String> roleNames) {
//        final List<String> rn = roleNames == null ? List.of() :
//                roleNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
//
//        log.info("RBAC[setRolesForUser] userId={} roles.count={}", userId, rn.size());
//
//        User u = userRepo.findById(userId)
//                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
//
//        Set<AppRole> roles = new HashSet<>(roleRepo.findByNameIn(rn));
//        int before = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
//
//        u.setDynRoles(roles);
//        userRepo.save(u);
//
//        int after = u.getDynRoles() == null ? 0 : u.getDynRoles().size();
//        log.debug("RBAC[setRolesForUser] userId={} roles.before={} roles.after={}", userId, before, after);
//    }
//
//}
