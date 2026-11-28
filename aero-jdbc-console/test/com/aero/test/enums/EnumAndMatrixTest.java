package com.aero.test.enums;

import com.aero.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EnumAndMatrixTest {

    @Test
    @DisplayName("Enum: Role parsing case-insensitivity and invalid handling")
    public void testRoleParsing() {
        assertEquals(Role.ADMIN, Role.fromString("Admin"));
        assertEquals(Role.ADMIN, Role.fromString("ADMIN"));
        assertEquals(Role.OPERATIONS, Role.fromString("operations"));
        assertEquals(Role.FINANCE, Role.fromString("Finance"));
        assertEquals(Role.BUSINESS_MANAGER, Role.fromString("Business Manager"));
        assertNull(Role.fromString(null));
        assertThrows(IllegalArgumentException.class, () -> Role.fromString("SuperAdmin"));
    }

    @Test
    @DisplayName("Enum: UserStatus parsing")
    public void testUserStatusParsing() {
        assertEquals(UserStatus.ACTIVE, UserStatus.fromString("Active"));
        assertEquals(UserStatus.INACTIVE, UserStatus.fromString("inactive"));
        assertNull(UserStatus.fromString(null));
        assertThrows(IllegalArgumentException.class, () -> UserStatus.fromString("Deleted"));
    }

    @Test
    @DisplayName("Enum: CustomerStatus parsing")
    public void testCustomerStatusParsing() {
        assertEquals(CustomerStatus.ACTIVE, CustomerStatus.fromString("Active"));
        assertEquals(CustomerStatus.INACTIVE, CustomerStatus.fromString("inactive"));
        assertNull(CustomerStatus.fromString(null));
    }

    @Test
    @DisplayName("Enum: AssetType parsing")
    public void testAssetTypeParsing() {
        assertEquals(AssetType.AIRCRAFT, AssetType.fromString("Aircraft"));
        assertEquals(AssetType.ENGINE, AssetType.fromString("Engine"));
        assertEquals(AssetType.AVIONICS, AssetType.fromString("Avionics"));
        assertEquals(AssetType.GROUND_EQUIPMENT, AssetType.fromString("Ground Equipment"));
        assertEquals(AssetType.OTHER, AssetType.fromString("Other"));
        assertThrows(IllegalArgumentException.class, () -> AssetType.fromString("Drone"));
    }

    @Test
    @DisplayName("Enum: AssetStatus parsing")
    public void testAssetStatusParsing() {
        assertEquals(AssetStatus.AVAILABLE, AssetStatus.fromString("Available"));
        assertEquals(AssetStatus.LEASED, AssetStatus.fromString("Leased"));
        assertEquals(AssetStatus.UNDER_MAINTENANCE, AssetStatus.fromString("Under Maintenance"));
        assertEquals(AssetStatus.RETIRED, AssetStatus.fromString("Retired"));
    }

    @Test
    @DisplayName("Enum: LeaseStatus parsing")
    public void testLeaseStatusParsing() {
        assertEquals(LeaseStatus.DRAFT, LeaseStatus.fromString("Draft"));
        assertEquals(LeaseStatus.ACTIVE, LeaseStatus.fromString("Active"));
        assertEquals(LeaseStatus.DUE_FOR_RETURN, LeaseStatus.fromString("Due for Return"));
        assertEquals(LeaseStatus.OVERDUE, LeaseStatus.fromString("Overdue"));
        assertEquals(LeaseStatus.CLOSED, LeaseStatus.fromString("Closed"));
    }

    @Test
    @DisplayName("Enum: ReturnCondition parsing")
    public void testReturnConditionParsing() {
        assertEquals(ReturnCondition.GOOD, ReturnCondition.fromString("Good"));
        assertEquals(ReturnCondition.MINOR_DAMAGE, ReturnCondition.fromString("Minor Damage"));
        assertEquals(ReturnCondition.MAJOR_DAMAGE, ReturnCondition.fromString("Major Damage"));
    }

    @Test
    @DisplayName("Enum: DocumentType parsing")
    public void testDocumentTypeParsing() {
        assertEquals(DocumentType.CONTRACT, DocumentType.fromString("Contract"));
        assertEquals(DocumentType.AMENDMENT, DocumentType.fromString("Amendment"));
        assertEquals(DocumentType.OTHER, DocumentType.fromString("Other"));
    }

    @Test
    @DisplayName("Enum: ChargeType parsing")
    public void testChargeTypeParsing() {
        assertEquals(ChargeType.BASE_LEASE_RATE, ChargeType.fromString("Base Lease Rate"));
        assertEquals(ChargeType.MAINTENANCE, ChargeType.fromString("Maintenance"));
        assertEquals(ChargeType.INSURANCE, ChargeType.fromString("Insurance"));
        assertEquals(ChargeType.OTHER, ChargeType.fromString("Other"));
    }

    @Test
    @DisplayName("Enum: Frequency parsing")
    public void testFrequencyParsing() {
        assertEquals(Frequency.DAILY, Frequency.fromString("Daily"));
        assertEquals(Frequency.MONTHLY, Frequency.fromString("Monthly"));
    }

    @Test
    @DisplayName("Enum: BillingStatus parsing")
    public void testBillingStatusParsing() {
        assertEquals(BillingStatus.DRAFT, BillingStatus.fromString("Draft"));
        assertEquals(BillingStatus.PENDING, BillingStatus.fromString("Pending"));
        assertEquals(BillingStatus.INVOICED, BillingStatus.fromString("Invoiced"));
        assertEquals(BillingStatus.CLOSED, BillingStatus.fromString("Closed"));
        assertEquals(BillingStatus.CANCELLED, BillingStatus.fromString("Cancelled"));
    }

    @Test
    @DisplayName("Enum: NotificationType parsing")
    public void testNotificationTypeParsing() {
        assertEquals(NotificationType.UPCOMING_30, NotificationType.fromString("Upcoming-30"));
        assertEquals(NotificationType.UPCOMING_15, NotificationType.fromString("Upcoming-15"));
        assertEquals(NotificationType.UPCOMING_7, NotificationType.fromString("Upcoming-7"));
        assertEquals(NotificationType.OVERDUE, NotificationType.fromString("Overdue"));
    }

    @Test
    @DisplayName("RBAC: Admin permissions matrix verification")
    public void testAdminPermissions() {
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.USER_CREATE));
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.USER_UPDATE));
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.USER_DEACTIVATE));
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.AUDIT_VIEW));
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.AUDIT_EXPORT));
        assertTrue(Permission.isAllowed(Role.ADMIN, Permission.JOB_RUN));

        assertFalse(Permission.isAllowed(Role.ADMIN, Permission.CUSTOMER_CREATE));
        assertFalse(Permission.isAllowed(Role.ADMIN, Permission.LEASE_CREATE));
        assertFalse(Permission.isAllowed(Role.ADMIN, Permission.BILLING_CREATE));
    }

    @Test
    @DisplayName("RBAC: Operations permissions matrix verification")
    public void testOperationsPermissions() {
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.CUSTOMER_CREATE));
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.ASSET_CREATE));
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.LEASE_CREATE));
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.LEASE_CLOSE));
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.DOCUMENT_UPLOAD));
        assertTrue(Permission.isAllowed(Role.OPERATIONS, Permission.JOB_RUN));

        assertFalse(Permission.isAllowed(Role.OPERATIONS, Permission.USER_CREATE));
        assertFalse(Permission.isAllowed(Role.OPERATIONS, Permission.BILLING_CREATE));
        assertFalse(Permission.isAllowed(Role.OPERATIONS, Permission.AUDIT_VIEW));
    }

    @Test
    @DisplayName("RBAC: Finance permissions matrix verification")
    public void testFinancePermissions() {
        assertTrue(Permission.isAllowed(Role.FINANCE, Permission.CHARGE_CREATE));
        assertTrue(Permission.isAllowed(Role.FINANCE, Permission.BILLING_CREATE));
        assertTrue(Permission.isAllowed(Role.FINANCE, Permission.BILLING_STATUS_UPDATE));
        assertTrue(Permission.isAllowed(Role.FINANCE, Permission.BILLING_CORRECT));
        assertTrue(Permission.isAllowed(Role.FINANCE, Permission.BILLING_EXPORT));

        assertFalse(Permission.isAllowed(Role.FINANCE, Permission.USER_CREATE));
        assertFalse(Permission.isAllowed(Role.FINANCE, Permission.LEASE_CREATE));
        assertFalse(Permission.isAllowed(Role.FINANCE, Permission.LEASE_CLOSE));
        assertFalse(Permission.isAllowed(Role.FINANCE, Permission.JOB_RUN));
    }

    @Test
    @DisplayName("RBAC: Business Manager permissions matrix verification")
    public void testBusinessManagerPermissions() {
        assertTrue(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.CUSTOMER_VIEW));
        assertTrue(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.ASSET_VIEW));
        assertTrue(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.LEASE_VIEW));
        assertTrue(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.LEASE_OVERDUE_VIEW));
        assertTrue(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.BILLING_PENDING_VIEW));

        assertFalse(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.CUSTOMER_CREATE));
        assertFalse(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.LEASE_CREATE));
        assertFalse(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.BILLING_CREATE));
        assertFalse(Permission.isAllowed(Role.BUSINESS_MANAGER, Permission.USER_CREATE));
    }
}
