package com.rental.enums;

public enum AuditAction {
    // Authentication & Authorization
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    PASSWORD_RESET_REQUESTED,
    PASSWORD_RESET_COMPLETED,
    EMAIL_VERIFICATION_SENT,
    EMAIL_VERIFICATION_COMPLETED,
    
    // 2FA Management
    MFA_ENABLED,
    MFA_DISABLED,
    MFA_RECOVERY_REGENERATED,
    MFA_LOGIN_SUCCESS,
    MFA_LOGIN_FAILED,
    
    // User Management
    USER_CREATED,
    USER_UPDATED,
    USER_DELETED,
    ROLE_CHANGED,
    USER_STATUS_CHANGED,
    
    // Content Management
    ABOUT_US_CREATED,
    ABOUT_US_UPDATED,
    CONTACT_US_CREATED,
    CONTACT_US_UPDATED,
    CONTACT_US_DELETED,
    PRIVACY_POLICY_UPDATED,
    
    // Product/Rental Management
    PRODUCT_CREATED,
    PRODUCT_UPDATED,
    PRODUCT_DELETED,
    RENTAL_CREATED,
    RENTAL_STATUS_UPDATED,
    RENTAL_CANCELLED,
    DRIVER_WINDOW_UPDATED,
    
    // System Events
    SYSTEM_STARTUP,
    SYSTEM_SHUTDOWN,
    DATA_EXPORT,
    BULK_OPERATION,
    
    //Roles Based===================
    

    CONTACT_US_FIELD_DELETED,        // Deleted a specific Contact Us form field

    // ========= RBAC: Permissions =========
    RBAC_PERMISSION_CREATE,          // Create / update a permission definition

    // ========= RBAC: Roles =========
    RBAC_ROLE_CREATE,                // Create / update a role (name/description/base perms)
    RBAC_ROLE_DELETE,                // Delete a role (if you implement)
    RBAC_ROLE_PERMISSIONS_GRANT,     // Grant one or more permissions to a role
    RBAC_ROLE_PERMISSIONS_REVOKE,    // Revoke one or more permissions from a role

    // ========= RBAC: User ↔ Role Linking =========
    RBAC_ASSIGN_ROLES,               // Bulk assign roles to users (/assign)
    RBAC_UPDATE_USER_ROLES,          // Replace roles for a single user (PUT /users/{id}/roles)

    // ========= RBAC: Read / Listing ops (for auditability) =========
    RBAC_LIST_ROLES,                 // List roles (for admin UI)
    RBAC_LIST_PERMISSIONS,           // List permissions
    RBAC_LIST_USERS,                 // List users with roles for RBAC management

    // ========= Invitations (Admin onboarding) =========
    INVITES_VIEW,                    // List invitations
    INVITES_SEND,                    // Create/send invitations (single or bulk)
    INVITES_RESEND,                  // Resend invitation
    INVITES_REVOKE,                  // Revoke invitation

    // ========= Audit Log UI / Export =========
    AUDIT_LOGS_VIEW,                 // View audit logs (GET /audit)
    AUDIT_LOGS_EXPORT  ;              // Export audit logs CSV (GET /audit/export.csv)


    
    
    
}

//=============Above code is for Audit Logs===========

//package com.rental.enums;
//
///** Keep these tight and mapped 1:1 to UI pills. */
//public enum AuditAction {
//    LOGIN_SUCCESS,
//    LOGIN_FAILED,
//    ROLE_CHANGED,
//    PRIVACY_POLICY_UPDATED,
//    RENTAL_STATUS_UPDATED,
//    DRIVER_WINDOW_UPDATED,
//    MFA_ENABLED,
//    MFA_DISABLED,
//    MFA_RECOVERY_REGENERATED
//}
