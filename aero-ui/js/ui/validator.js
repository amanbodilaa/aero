/**
 * validator.js - Declarative validation engine
 * User Stories: US-01, US-02, US-06, US-09, US-11, US-22, US-24
 */
export const Validator = {
  validate(data, rules) {
    const errors = {};
    for (const [field, fieldRules] of Object.entries(rules)) {
      const val = data[field];
      for (const rule of fieldRules) {
        // Required
        if (rule.required) {
          if (val === undefined || val === null || String(val).trim() === '') {
            errors[field] = rule.message || 'This field is required.';
            break;
          }
        }

        // Skip subsequent checks if empty and not required
        if (val === undefined || val === null || String(val).trim() === '') {
          continue;
        }

        // Organization Name (cannot be purely numeric, must have alphabetic characters)
        if (rule.organizationName) {
          const str = String(val).trim();
          if (!/[a-zA-Z]/.test(str)) {
            errors[field] = rule.message || 'Organization name must contain alphabetic characters and cannot be purely numeric.';
            break;
          }
          if (/^[\d\s\-_.,#&/\\()]+$/.test(str) && !/[a-zA-Z]/.test(str)) {
            errors[field] = rule.message || 'Organization name cannot consist solely of numbers or symbols.';
            break;
          }
        }

        // Person Name (human name: NO numerical digits allowed, letters/spaces/hyphen/period/apostrophe only)
        if (rule.personName) {
          const str = String(val).trim();
          if (/\d/.test(str)) {
            errors[field] = rule.message || 'Person name cannot contain numerical digits.';
            break;
          }
          if (!/^[a-zA-Z\s.'\-]+$/.test(str)) {
            errors[field] = rule.message || 'Person name must only contain letters, spaces, hyphens, and apostrophes.';
            break;
          }
          if (!/[a-zA-Z].*[a-zA-Z]/.test(str)) {
            errors[field] = rule.message || 'Person name must contain at least 2 letters.';
            break;
          }
        }

        // Email format
        if (rule.email) {
          const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
          if (!emailRegex.test(String(val).trim())) {
            errors[field] = rule.message || 'Please enter a valid email address.';
            break;
          }
        }

        // Phone format (7-15 digits, optional leading +)
        if (rule.phone) {
          const raw = String(val).trim();
          if (/^[-()\s]/.test(raw) || /--/.test(raw)) {
            errors[field] = rule.message || 'Phone number must start with a numeric digit and cannot contain leading or consecutive hyphens.';
            break;
          }
          const phoneRegex = /^(\+?[0-9]{7,15})$/;
          if (!phoneRegex.test(raw.replace(/[\s-]/g, ''))) {
            errors[field] = rule.message || 'Please enter a valid phone number (7-15 digits).';
            break;
          }
        }

        // Max Length
        if (rule.maxLength && String(val).length > rule.maxLength) {
          errors[field] = rule.message || `Maximum ${rule.maxLength} characters allowed.`;
          break;
        }

        // Number check
        if (rule.number && isNaN(Number(val))) {
          errors[field] = rule.message || 'Must be a valid number.';
          break;
        }

        // Positive check
        if (rule.positive && Number(val) <= 0) {
          errors[field] = rule.message || 'Must be greater than 0.';
          break;
        }

        // Max Decimals (e.g. 2 decimals for currency)
        if (rule.maxDecimals !== undefined) {
          const parts = String(val).split('.');
          if (parts[1] && parts[1].length > rule.maxDecimals) {
            errors[field] = rule.message || `At most ${rule.maxDecimals} decimal places allowed.`;
            break;
          }
        }

        // Date not in future
        if (rule.dateNotFuture) {
          const d = new Date(val + 'T00:00:00');
          const today = new Date();
          today.setHours(0,0,0,0);
          if (d > today) {
            errors[field] = rule.message || 'Date cannot be in the future.';
            break;
          }
        }

        // Custom predicate
        if (typeof rule.custom === 'function') {
          const customResult = rule.custom(val, data);
          if (customResult !== true) {
            errors[field] = customResult || rule.message || 'Validation failed.';
            break;
          }
        }
      }
    }

    return {
      isValid: Object.keys(errors).length === 0,
      errors
    };
  }
};
