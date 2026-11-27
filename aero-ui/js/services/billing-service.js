/**
 * billing-service.js - Billing calculations, expected amounts and duplicate detection
 * User Stories: US-22 to US-27
 */
import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';

export const BillingService = {
  calculateExpectedAmount(leaseId, periodStartStr, periodEndStr) {
    if (!leaseId || !periodStartStr || !periodEndStr) return 0;
    const start = new Date(periodStartStr + 'T00:00:00');
    const end = new Date(periodEndStr + 'T00:00:00');
    if (end < start) return 0;

    const days = Math.round((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24)) + 1;
    const charges = Store.list('charges').filter(c => c.leaseId === leaseId);

    let total = 0;
    for (const c of charges) {
      const effDate = new Date(c.effectiveDate + 'T00:00:00');
      if (effDate <= end) {
        if (c.frequency === 'Daily') {
          total += c.rate * days;
        } else if (c.frequency === 'Monthly') {
          // Standard business rule from Design Doc: Monthly = rate * (days / 30)
          total += c.rate * (days / 30);
        }
      }
    }

    return Math.round(total * 100) / 100;
  },

  calculateVariance(billedAmount, expectedAmount) {
    const billed = Number(billedAmount) || 0;
    const expected = Number(expectedAmount) || 0;
    return Math.round((billed - expected) * 100) / 100;
  },

  checkDuplicateBilling(leaseId, periodStartStr, periodEndStr, excludeBillingId = null) {
    const billings = Store.list('billing').filter(b => b.leaseId === leaseId && b.id !== excludeBillingId);
    const reqStart = new Date(periodStartStr + 'T00:00:00');
    const reqEnd = new Date(periodEndStr + 'T00:00:00');

    for (const b of billings) {
      if (b.status === CONFIG.BILLING_STATUS.CANCELLED) continue;
      const bStart = new Date(b.periodStart + 'T00:00:00');
      const bEnd = new Date(b.periodEnd + 'T00:00:00');

      if (reqStart <= bEnd && reqEnd >= bStart) {
        return {
          duplicate: true,
          conflictingRecord: b
        };
      }
    }
    return { duplicate: false };
  },

  getValidNextStatuses(currentStatus) {
    switch (currentStatus) {
      case CONFIG.BILLING_STATUS.DRAFT:
        return [CONFIG.BILLING_STATUS.PENDING, CONFIG.BILLING_STATUS.CANCELLED];
      case CONFIG.BILLING_STATUS.PENDING:
        return [CONFIG.BILLING_STATUS.INVOICED, CONFIG.BILLING_STATUS.CANCELLED];
      case CONFIG.BILLING_STATUS.INVOICED:
        return [CONFIG.BILLING_STATUS.CLOSED, CONFIG.BILLING_STATUS.CANCELLED];
      case CONFIG.BILLING_STATUS.CLOSED:
      case CONFIG.BILLING_STATUS.CANCELLED:
      default:
        return [];
    }
  }
};
