/**
 * store.js - Central Data Store backed by LocalStorage with Auto-Auditing
 * User Stories: US-01 to US-32
 */
import { CONFIG } from './config.js';
import { logAudit } from './audit.js';

export const Store = {
  _getKey(collection) {
    return CONFIG.STORAGE_PREFIX + collection;
  },

  list(collection) {
    const raw = localStorage.getItem(this._getKey(collection));
    return raw ? JSON.parse(raw) : [];
  },

  get(collection, id) {
    const items = this.list(collection);
    return items.find(item => item.id === id) || null;
  },

  nextId(collection, prefix) {
    const items = this.list(collection);
    let max = 0;
    for (const item of items) {
      if (item.id && item.id.startsWith(prefix + '-')) {
        const num = parseInt(item.id.replace(prefix + '-', ''), 10);
        if (!isNaN(num) && num > max) max = num;
      }
    }
    return `${prefix}-${String(max + 1).padStart(4, '0')}`;
  },

  create(collection, data, prefix, auditReason = 'Record created') {
    const items = this.list(collection);
    const id = data.id || this.nextId(collection, prefix);
    const now = new Date().toISOString();
    
    const currentUser = JSON.parse(sessionStorage.getItem('aero.current_user') || 'null') || { id: 'USR-0001', name: 'Admin' };
    
    const record = {
      ...data,
      id,
      createdAt: now,
      updatedAt: now,
      createdBy: currentUser.id
    };

    items.push(record);
    localStorage.setItem(this._getKey(collection), JSON.stringify(items));

    logAudit({
      action: 'CREATE',
      entityType: collection,
      entityId: id,
      oldValue: null,
      newValue: record,
      reason: auditReason
    });

    return record;
  },

  update(collection, id, updates, auditReason = 'Record updated') {
    const items = this.list(collection);
    const index = items.findIndex(it => it.id === id);
    if (index === -1) return null;

    const oldRecord = { ...items[index] };
    const record = {
      ...oldRecord,
      ...updates,
      id,
      updatedAt: new Date().toISOString()
    };

    items[index] = record;
    localStorage.setItem(this._getKey(collection), JSON.stringify(items));

    logAudit({
      action: 'UPDATE',
      entityType: collection,
      entityId: id,
      oldValue: oldRecord,
      newValue: record,
      reason: auditReason
    });

    return record;
  },

  delete(collection, id, auditReason = 'Record deleted') {
    const items = this.list(collection);
    const index = items.findIndex(it => it.id === id);
    if (index === -1) return false;

    const oldRecord = items[index];
    items.splice(index, 1);
    localStorage.setItem(this._getKey(collection), JSON.stringify(items));

    logAudit({
      action: 'DELETE',
      entityType: collection,
      entityId: id,
      oldValue: oldRecord,
      newValue: null,
      reason: auditReason
    });

    return true;
  },

  saveRaw(collection, items) {
    localStorage.setItem(this._getKey(collection), JSON.stringify(items));
  },

  reset() {
    const keysToRemove = [];
    for (let i = 0; i < localStorage.length; i++) {
      const k = localStorage.key(i);
      if (k && k.startsWith(CONFIG.STORAGE_PREFIX)) {
        keysToRemove.push(k);
      }
    }
    keysToRemove.forEach(k => localStorage.removeItem(k));
  }
};
