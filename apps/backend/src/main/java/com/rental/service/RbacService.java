package com.rental.service;

import com.rental.entity.User;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.Authentication;

public interface RbacService {
    boolean has(String permissionName);
    boolean has(Authentication auth, String permissionName);

    void createPermission(String name, String description);
    void createRole(String name, String description, List<String> permissionNames);

    void grantPermissionsToRole(String roleName, List<String> permissionNames);
    void revokePermissionsFromRole(String roleName, List<String> permissionNames);

    void assignRolesToUser(String email, List<String> roleNames);
    void assignRolesToUsers(List<Long> userIds, List<String> roleNames);

    Set<String> effectivePermissions(User user);
    
    public void setRolesForUser(Long userId, List<String> roleNames);
    
    
}
