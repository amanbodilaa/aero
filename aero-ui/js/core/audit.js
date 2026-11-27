/**
 * audit.js - Immutable transaction and governance logging
 * User Stories: US-04, US-31
 */
import { CONFIG } from './config.js';
import { getTodayDateString } from './clock.js';

const AUDIT_KEY = CONFIG.STORAGE_PREFIX + 'audits';

export function getAuditEntries() {
  const raw = localStorage.getItem(AUDIT_KEY);
  return raw ? JSON.parse(raw) : [];
}

export function logAudit({ action, entityType, entityId, oldValue = null, newValue = null, reason = '', user = null }) {
  const entries = getAuditEntries();
  const nextNum = entries.length + 1;
  const id = 'AUD-' + String(nextNum).padStart(4, '0');
  
  const currentUser = user || JSON.parse(sessionStorage.getItem('aero.current_user') || 'null') || {
    id: 'USR-SYS',
    name: 'System',
    role: 'System'
  };

  const newEntry = {
    id,
    timestamp: new Date().toISOString(),
    displayDate: getTodayDateString(),
    userId: currentUser.id || 'USR-ANON',
    userName: currentUser.name || 'Anonymous',
    role: currentUser.role || 'Unknown',
    action,
    entityType,
    entityId: entityId || '-',
    oldValue: oldValue ? JSON.stringify(oldValue) : '-',
    newValue: newValue ? JSON.stringify(newValue) : '-',
    reason: reason || '-'
  };

  entries.unshift(newEntry);
  localStorage.setItem(AUDIT_KEY, JSON.stringify(entries));
  return newEntry;
}
