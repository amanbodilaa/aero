/**
 * config.js - Central configuration constants
 * User Stories: US-01 to US-32
 */
export const CONFIG = {
  APP_NAME: 'Aero Service Cost Optimization Platform',
  STORAGE_PREFIX: 'aero.v1.',
  DEFAULT_CURRENCY: 'USD',
  PAGE_SIZE: 10,

  ROLES: {
    ADMIN: 'Admin',
    OPERATIONS: 'Operations',
    FINANCE: 'Finance',
    BUSINESS_MANAGER: 'Business Manager'
  },

  USER_STATUS: {
    ACTIVE: 'Active',
    INACTIVE: 'Inactive'
  },

  CUSTOMER_STATUS: {
    ACTIVE: 'Active',
    INACTIVE: 'Inactive'
  },

  ASSET_TYPES: ['Aircraft', 'Engine', 'Avionics', 'Ground Equipment', 'Other'],

  ASSET_STATUS: {
    AVAILABLE: 'Available',
    LEASED: 'Leased',
    UNDER_MAINTENANCE: 'Under Maintenance',
    RETIRED: 'Retired'
  },

  LEASE_STATUS: {
    DRAFT: 'Draft',
    ACTIVE: 'Active',
    DUE_FOR_RETURN: 'Due for Return',
    OVERDUE: 'Overdue',
    CLOSED: 'Closed'
  },

  RETURN_CONDITIONS: ['Good', 'Minor Damage', 'Major Damage'],

  DOCUMENT_TYPES: ['Contract', 'Amendment', 'Other'],
  MAX_DOC_SIZE_BYTES: 10 * 1024 * 1024, // 10MB
  ALLOWED_DOC_EXTENSIONS: ['.pdf', '.docx', '.jpg', '.png'],

  CHARGE_TYPES: ['Base Lease Rate', 'Maintenance', 'Insurance', 'Other'],
  CHARGE_FREQUENCIES: ['Daily', 'Monthly'],

  BILLING_STATUS: {
    DRAFT: 'Draft',
    PENDING: 'Pending',
    INVOICED: 'Invoiced',
    CLOSED: 'Closed',
    CANCELLED: 'Cancelled'
  },

  NOTIFICATION_TYPES: {
    UPCOMING_30: 'Upcoming-30',
    UPCOMING_15: 'Upcoming-15',
    UPCOMING_7: 'Upcoming-7',
    OVERDUE: 'Overdue'
  },

  RULES: {
    DUE_WINDOW_DAYS: 30,
    ALERT_DAYS: [30, 15, 7],
    PASSWORD_MIN_LENGTH: 8,
    RESET_TOKEN_EXPIRY_MINUTES: 30
  }
};
