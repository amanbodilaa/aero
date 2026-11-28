/**
 * clock.js - Date formatting and system clock utilities
 * User Stories: US-11, US-18, US-20
 */

// Clear any previous override
try {
  localStorage.removeItem('aero.v1.demo_date_override');
} catch (e) {}

export function getTodayDateString() {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function getTodayDate() {
  const str = getTodayDateString();
  return new Date(str + 'T00:00:00');
}

export function formatDateDisplay(isoDateString) {
  if (!isoDateString) return '-';
  try {
    const parts = isoDateString.split('-');
    if (parts.length !== 3) return isoDateString;
    const date = new Date(isoDateString + 'T00:00:00');
    return new Intl.DateTimeFormat('en-GB', {
      day: '2-digit',
      month: 'short',
      year: 'numeric'
    }).format(date);
  } catch (e) {
    return isoDateString;
  }
}

export function formatCurrency(amount, currency = 'USD') {
  if (amount === undefined || amount === null || isNaN(amount)) return '$0.00';
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  }).format(amount);
}
