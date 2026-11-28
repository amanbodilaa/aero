/**
 * phone.js - International Country Code Phone Component & Validation
 * Provides pre-configured country dial codes, national length constraints,
 * E.164 parsing and validation.
 */

export const COUNTRIES = [
  { iso: 'US', name: 'United States', code: '+1', flag: '🇺🇸', digits: [10], example: '415 555 2671' },
  { iso: 'CA', name: 'Canada', code: '+1', flag: '🇨🇦', digits: [10], example: '416 555 1234' },
  { iso: 'GB', name: 'United Kingdom', code: '+44', flag: '🇬🇧', digits: [10, 11], example: '7911 123456' },
  { iso: 'IN', name: 'India', code: '+91', flag: '🇮🇳', digits: [10], example: '98765 43210' },
  { iso: 'AE', name: 'United Arab Emirates', code: '+971', flag: '🇦🇪', digits: [9], example: '50 123 4567' },
  { iso: 'AU', name: 'Australia', code: '+61', flag: '🇦🇺', digits: [9], example: '412 345 678' },
  { iso: 'DE', name: 'Germany', code: '+49', flag: '🇩🇪', digits: [10, 11], example: '151 23456789' },
  { iso: 'FR', name: 'France', code: '+33', flag: '🇫🇷', digits: [9], example: '6 12 34 56 78' },
  { iso: 'SG', name: 'Singapore', code: '+65', flag: '🇸🇬', digits: [8], example: '8123 4567' },
  { iso: 'JP', name: 'Japan', code: '+81', flag: '🇯🇵', digits: [10], example: '90 1234 5678' },
  { iso: 'CH', name: 'Switzerland', code: '+41', flag: '🇨🇭', digits: [9], example: '79 123 45 67' },
  { iso: 'NL', name: 'Netherlands', code: '+31', flag: '🇳🇱', digits: [9], example: '6 12345678' },
  { iso: 'SE', name: 'Sweden', code: '+46', flag: '🇸🇪', digits: [9, 10], example: '70 123 45 67' },
  { iso: 'BR', name: 'Brazil', code: '+55', flag: '🇧🇷', digits: [10, 11], example: '11 91234 5678' },
  { iso: 'MX', name: 'Mexico', code: '+52', flag: '🇲🇽', digits: [10], example: '55 1234 5678' },
  { iso: 'SA', name: 'Saudi Arabia', code: '+966', flag: '🇸🇦', digits: [9], example: '50 123 4567' },
  { iso: 'QA', name: 'Qatar', code: '+974', flag: '🇶🇦', digits: [8], example: '3312 3456' },
  { iso: 'NZ', name: 'New Zealand', code: '+64', flag: '🇳🇿', digits: [8, 9, 10], example: '21 123 4567' },
  { iso: 'IE', name: 'Ireland', code: '+353', flag: '🇮🇪', digits: [9], example: '85 123 4567' },
  { iso: 'ZA', name: 'South Africa', code: '+27', flag: '🇿🇦', digits: [9], example: '71 123 4567' },
  { iso: 'CN', name: 'China', code: '+86', flag: '🇨🇳', digits: [11], example: '138 0013 8000' }
];

export function parseStoredPhone(fullPhoneStr) {
  if (!fullPhoneStr) return { iso: 'US', code: '+1', nationalNumber: '' };
  const cleaned = String(fullPhoneStr).trim();

  // Match against known dial codes (longest prefix first)
  const sorted = [...COUNTRIES].sort((a, b) => b.code.length - a.code.length);
  for (const c of sorted) {
    if (cleaned.startsWith(c.code)) {
      return {
        iso: c.iso,
        code: c.code,
        nationalNumber: cleaned.slice(c.code.length).replace(/[\s\-()]/g, '')
      };
    }
  }

  // Fallback
  return {
    iso: 'US',
    code: '+1',
    nationalNumber: cleaned.replace(/[\s\-()+]/g, '')
  };
}

export function validatePhoneNumber(iso, nationalNumber) {
  const country = COUNTRIES.find(c => c.iso === iso) || COUNTRIES[0];
  const raw = String(nationalNumber || '').trim();

  if (!raw) {
    return { isValid: false, message: 'Phone number is required.' };
  }

  // Reject leading hyphens, leading symbols, or leading non-digits
  if (/^[-()\s]/.test(raw) || !/^\d/.test(raw)) {
    return { isValid: false, message: 'Phone number must begin with a numeric digit and cannot start with hyphens or symbols.' };
  }

  // Reject consecutive hyphens
  if (/--/.test(raw)) {
    return { isValid: false, message: 'Phone number cannot contain consecutive hyphens.' };
  }

  // Reject trailing hyphens
  if (/-$/.test(raw)) {
    return { isValid: false, message: 'Phone number cannot end with a hyphen.' };
  }

  // Reject any character that is not a digit, space, or hyphen
  if (!/^[\d\s\-()]+$/.test(raw)) {
    return { isValid: false, message: 'Phone number contains invalid characters. Only digits, spaces, and hyphens are allowed.' };
  }

  const digitsOnly = raw.replace(/[\s\-()]/g, '');

  if (!/^\d+$/.test(digitsOnly)) {
    return { isValid: false, message: 'Phone number must contain only numeric digits.' };
  }

  const allowedLengths = country.digits;
  if (!allowedLengths.includes(digitsOnly.length)) {
    const lengthStr = allowedLengths.length === 1 ? `${allowedLengths[0]} digits` : `${allowedLengths.join(' or ')} digits`;
    return {
      isValid: false,
      message: `Invalid number length for ${country.name} (${country.code}). Expected exactly ${lengthStr} (e.g. ${country.example}).`
    };
  }

  return {
    isValid: true,
    fullNumber: `${country.code}${digitsOnly}`,
    country
  };
}
