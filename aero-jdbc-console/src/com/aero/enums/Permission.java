package com.aero.enums;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public enum Permission {
    // Users
    USER_CREATE,
    USER_UPDATE,
    USER_DEACTIVATE,

    // Audit
    AUDIT_VIEW,
    AUDIT_EXPORT,

    // Customers
    CUSTOMER_CREATE,
    CUSTOMER_UPDATE,
    CUSTOMER_DEACTIVATE,
    CUSTOMER_VIEW,

    // Assets
    ASSET_CREATE,
    ASSET_UPDATE,
    ASSET_VIEW,

    // Leases
    LEASE_CREATE,
    LEASE_UPDATE,
    LEASE_CLOSE,
    LEASE_VIEW,
    LEASE_OVERDUE_VIEW,

    // Documents
    DOCUMENT_UPLOAD,
    DOCUMENT_VIEW,
    DOCUMENT_DOWNLOAD,

    // Notifications
    NOTIFICATION_VIEW,
    NOTIFICATION_MARK_READ,

    // Daily Jobs
    JOB_RUN,

    // Charges
    CHARGE_CREATE,
    CHARGE_UPDATE,
    CHARGE_VIEW,

    // Billing
    BILLING_CREATE,
    BILLING_STATUS_UPDATE,
    BILLING_CORRECT,
    BILLING_PENDING_VIEW,
    BILLING_VIEW,
    BILLING_EXPORT;

    private static final Map<Role, Set<Permission>> ROLE_PERMISSIONS = new HashMap<>();

    static {
        // Admin: User management, Audit, Daily Jobs
        ROLE_PERMISSIONS.put(Role.ADMIN, EnumSet.of(
            USER_CREATE, USER_UPDATE, USER_DEACTIVATE,
            AUDIT_VIEW, AUDIT_EXPORT,
            JOB_RUN
        ));

        // Operations: Customers, Assets, Leases, Documents, Notifications, Daily Jobs
        ROLE_PERMISSIONS.put(Role.OPERATIONS, EnumSet.of(
            CUSTOMER_CREATE, CUSTOMER_UPDATE, CUSTOMER_DEACTIVATE, CUSTOMER_VIEW,
            ASSET_CREATE, ASSET_UPDATE, ASSET_VIEW,
            LEASE_CREATE, LEASE_UPDATE, LEASE_CLOSE, LEASE_VIEW, LEASE_OVERDUE_VIEW,
            DOCUMENT_UPLOAD, DOCUMENT_VIEW, DOCUMENT_DOWNLOAD,
            NOTIFICATION_VIEW, NOTIFICATION_MARK_READ,
            JOB_RUN
        ));

        // Finance: Customer/Asset/Lease (view only), Documents (view/download), Charges (write), Billing (write/view)
        ROLE_PERMISSIONS.put(Role.FINANCE, EnumSet.of(
            CUSTOMER_VIEW,
            ASSET_VIEW,
            LEASE_VIEW,
            DOCUMENT_VIEW, DOCUMENT_DOWNLOAD,
            CHARGE_CREATE, CHARGE_UPDATE, CHARGE_VIEW,
            BILLING_CREATE, BILLING_STATUS_UPDATE, BILLING_CORRECT, BILLING_PENDING_VIEW, BILLING_VIEW, BILLING_EXPORT
        ));

        // Business Manager: Customer/Asset/Lease/Billing (view only), Overdue, Documents (view/download), Notifications
        ROLE_PERMISSIONS.put(Role.BUSINESS_MANAGER, EnumSet.of(
            CUSTOMER_VIEW,
            ASSET_VIEW,
            LEASE_VIEW, LEASE_OVERDUE_VIEW,
            DOCUMENT_VIEW, DOCUMENT_DOWNLOAD,
            CHARGE_VIEW,
            BILLING_VIEW, BILLING_PENDING_VIEW,
            NOTIFICATION_VIEW, NOTIFICATION_MARK_READ
        ));
    }

    public static boolean isAllowed(Role role, Permission permission) {
        if (role == null || permission == null) return false;
        Set<Permission> set = ROLE_PERMISSIONS.get(role);
        return set != null && set.contains(permission);
    }
}
