/**
 * clock.js - Date management with simulation support
 * User Stories: US-11, US-18, US-20
 */
const CLOCK_STORAGE_KEY = 'aero.v1.demo_date_override';

export function getTodayDateString() {
  const override = localStorage.getItem(CLOCK_STORAGE_KEY);
  if (override) {
    return override;
  }
  const now = new Date();
  return now.toISOString().split('T')[0];
}

export function getTodayDate() {
  return new Date(getTodayDateString() + 'T00:00:00');
}

export function setDemoDateOverride(dateString) {
  if (dateString) {
    localStorage.setItem(CLOCK_STORAGE_KEY, dateString);
  } else {
    localStorage.removeItem(CLOCK_STORAGE_KEY);
  }
  window.dispatchEvent(new CustomEvent('aero:date-changed', { detail: { date: getTodayDateString() } }));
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
