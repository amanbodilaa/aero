package com.aero.util;

import com.aero.exception.DataAccessException;
import com.aero.exception.DuplicateException;
import com.aero.exception.ValidationException;

import java.sql.SQLException;

public class SqlErrorHandler {

    public static RuntimeException translate(SQLException ex, String defaultMessage) {
        String sqlState = ex.getSQLState();
        String msg = ex.getMessage();

        if (sqlState != null) {
            // Unique violation (23505)
            if ("23505".equals(sqlState)) {
                if (msg.contains("uq_users_email")) {
                    return new DuplicateException("A user with this email already exists.");
                } else if (msg.contains("ux_customers_name_email")) {
                    return new DuplicateException("A customer with this name and email already exists.");
                } else if (msg.contains("uq_assets_serial")) {
                    return new DuplicateException("An asset with this serial number already exists.");
                } else if (msg.contains("uq_documents_version")) {
                    return new DuplicateException("The document version already exists.");
                } else if (msg.contains("uq_notifications_dedupe")) {
                    return new DuplicateException("A notification for this event has already been sent.");
                } else if (msg.contains("uq_reset_token_hash")) {
                    return new DuplicateException("This reset token hash is already in use.");
                }
                return new DuplicateException("A duplicate record already exists: " + ex.getMessage());
            }

            // Exclusion violation / Overlap (23P01)
            if ("23P01".equals(sqlState)) {
                if (msg.contains("ex_leases_no_overlap")) {
                    return new ValidationException("This asset already has a lease that overlaps these dates.");
                } else if (msg.contains("ex_billing_no_overlap")) {
                    return new ValidationException("A billing record already covers part of this period for this lease.");
                }
                return new ValidationException("Exclusion constraint violation: " + ex.getMessage());
            }

            // Check or Trigger violation (23514)
            if ("23514".equals(sqlState)) {
                if (msg.contains("ck_billing_complete")) {
                    return new ValidationException("Amount and billing date are required before this status.");
                } else if (msg.contains("ck_billing_cancel_reason")) {
                    return new ValidationException("A reason is required to cancel a billing record.");
                } else if (msg.contains("ck_leases_dates")) {
                    return new ValidationException("Lease end date must be after start date.");
                } else if (msg.contains("ck_leases_closed")) {
                    return new ValidationException("A closed lease must include return date, condition, and closure timestamp.");
                } else if (msg.contains("ck_customers_phone")) {
                    return new ValidationException("Invalid phone format (must be 10 digits or + with 7 to 15 digits).");
                } else if (msg.contains("ck_customers_email_format") || msg.contains("ck_users_email_format")) {
                    return new ValidationException("Invalid email format.");
                } else if (msg.contains("ck_documents_size")) {
                    return new ValidationException("Document size must be between 1 byte and 10 MB.");
                }
                // Return clean trigger message
                int detailIndex = msg.indexOf("Where:");
                String clean = detailIndex > 0 ? msg.substring(0, detailIndex).trim() : msg.trim();
                return new ValidationException(clean);
            }

            // Foreign key violation (23503)
            if ("23503".equals(sqlState)) {
                return new ValidationException("Referenced record does not exist or cannot be modified.");
            }
        }

        return new DataAccessException(defaultMessage + ": " + ex.getMessage(), sqlState, ex);
    }
}
