/**
 * lease-service.js - Lease lifecycle calculations and business rules
 * User Stories: US-11, US-13, US-16, US-18, US-19
 */
import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { getTodayDateString, getTodayDate } from '../core/clock.js';

export const LeaseService = {
  calculateDuration(startDateStr, endDateStr) {
    if (!startDateStr || !endDateStr) return null;
    const start = new Date(startDateStr + 'T00:00:00');
    const end = new Date(endDateStr + 'T00:00:00');
    if (isNaN(start.getTime()) || isNaN(end.getTime()) || end < start) {
      return null;
    }
    // Inclusive duration: (end - start + 1 day)
    const diffMs = end.getTime() - start.getTime();
    const days = Math.round(diffMs / (1000 * 60 * 60 * 24)) + 1;

    const months = Math.floor(days / 30);
    const remainingDays = days % 30;

    let text = `${days} days`;
    if (months > 0) {
      text += ` (${months} mo${remainingDays > 0 ? ` ${remainingDays} d` : ''})`;
    }

    return { days, months, remainingDays, text };
  },

  deriveStatus(lease, simulatedTodayStr = null) {
    if (lease.status === CONFIG.LEASE_STATUS.CLOSED) {
      return CONFIG.LEASE_STATUS.CLOSED;
    }
    if (lease.status === CONFIG.LEASE_STATUS.DRAFT) {
      return CONFIG.LEASE_STATUS.DRAFT;
    }

    const todayStr = simulatedTodayStr || getTodayDateString();
    const today = new Date(todayStr + 'T00:00:00');
    const endDate = new Date(lease.endDate + 'T00:00:00');
    const startDate = new Date(lease.startDate + 'T00:00:00');

    if (endDate < today) {
      return CONFIG.LEASE_STATUS.OVERDUE;
    }

    // Due for Return window: 30 days before end date
    const diffDays = Math.ceil((endDate.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
    if (diffDays <= CONFIG.RULES.DUE_WINDOW_DAYS && diffDays >= 0) {
      return CONFIG.LEASE_STATUS.DUE_FOR_RETURN;
    }

    return CONFIG.LEASE_STATUS.ACTIVE;
  },

  checkAssetOverlap(assetId, startDateStr, endDateStr, excludeLeaseId = null) {
    const leases = Store.list('leases');
    const reqStart = new Date(startDateStr + 'T00:00:00');
    const reqEnd = new Date(endDateStr + 'T00:00:00');

    for (const l of leases) {
      if (l.id === excludeLeaseId) continue;
      if (l.assetId !== assetId) continue;
      if (l.status === CONFIG.LEASE_STATUS.CLOSED) continue;

      const lStart = new Date(l.startDate + 'T00:00:00');
      const lEnd = new Date(l.endDate + 'T00:00:00');

      // Check date range intersection: (StartA <= EndB) and (EndA >= StartB)
      if (reqStart <= lEnd && reqEnd >= lStart) {
        return {
          conflict: true,
          conflictingLease: l
        };
      }
    }
    return { conflict: false };
  },

  canCloseLease(leaseId) {
    const billings = Store.list('billing').filter(b => b.leaseId === leaseId);
    const incomplete = billings.filter(b => b.status === CONFIG.BILLING_STATUS.DRAFT || !b.amount || !b.periodEnd);
    if (incomplete.length > 0) {
      return {
        canClose: false,
        reason: `Cannot close lease: contains ${incomplete.length} pending or incomplete billing record(s) (${incomplete.map(b => b.id).join(', ')}).`
      };
    }
    return { canClose: true };
  },

  closeLease(leaseId, actualReturnDate, returnCondition, reason = 'Lease closed normally') {
    const validation = this.canCloseLease(leaseId);
    if (!validation.canClose) {
      throw new Error(validation.reason);
    }

    const lease = Store.get('leases', leaseId);
    if (!lease) throw new Error('Lease not found');

    const updated = Store.update('leases', leaseId, {
      status: CONFIG.LEASE_STATUS.CLOSED,
      actualReturnDate,
      returnCondition,
      closedAt: new Date().toISOString()
    }, reason);

    // Free asset to Available (US-19)
    Store.update('assets', lease.assetId, {
      status: CONFIG.ASSET_STATUS.AVAILABLE
    }, `Freed from closed lease ${leaseId}`);

    return updated;
  },

  refreshAllStatuses() {
    const leases = Store.list('leases');
    let changed = false;
    for (const l of leases) {
      const derived = this.deriveStatus(l);
      if (derived !== l.status) {
        Store.update('leases', l.id, { status: derived }, `Automated status sync to ${derived}`);
        changed = true;
      }
    }
    return changed;
  }
};
