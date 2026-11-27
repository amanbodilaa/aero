/**
 * metrics.js - Centralized Single-Source-of-Truth KPIs and Analytics
 * Reconciliation Rule: Management Dashboard = Operations + Finance figures (US-30)
 */
import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';

export const Metrics = {
  getOperationsMetrics() {
    const leases = Store.list('leases');
    const assets = Store.list('assets');

    const activeLeases = leases.filter(l => l.status === CONFIG.LEASE_STATUS.ACTIVE).length;
    const dueForReturn = leases.filter(l => l.status === CONFIG.LEASE_STATUS.DUE_FOR_RETURN).length;
    const overdueLeases = leases.filter(l => l.status === CONFIG.LEASE_STATUS.OVERDUE).length;
    const closedLeases = leases.filter(l => l.status === CONFIG.LEASE_STATUS.CLOSED).length;
    const draftLeases = leases.filter(l => l.status === CONFIG.LEASE_STATUS.DRAFT).length;

    const assetsByStatus = {
      [CONFIG.ASSET_STATUS.AVAILABLE]: assets.filter(a => a.status === CONFIG.ASSET_STATUS.AVAILABLE).length,
      [CONFIG.ASSET_STATUS.LEASED]: assets.filter(a => a.status === CONFIG.ASSET_STATUS.LEASED).length,
      [CONFIG.ASSET_STATUS.UNDER_MAINTENANCE]: assets.filter(a => a.status === CONFIG.ASSET_STATUS.UNDER_MAINTENANCE).length,
      [CONFIG.ASSET_STATUS.RETIRED]: assets.filter(a => a.status === CONFIG.ASSET_STATUS.RETIRED).length
    };

    return {
      activeLeases,
      dueForReturn,
      overdueLeases,
      closedLeases,
      draftLeases,
      totalLeases: leases.length,
      assetsByStatus,
      totalAssets: assets.length
    };
  },

  getFinanceMetrics() {
    const billings = Store.list('billing');
    const corrections = Store.list('billing_corrections');

    let totalBilled = 0;
    let totalExpected = 0;
    let pendingAmount = 0;
    let invoicedAmount = 0;
    let closedAmount = 0;

    const countByStatus = {
      [CONFIG.BILLING_STATUS.DRAFT]: 0,
      [CONFIG.BILLING_STATUS.PENDING]: 0,
      [CONFIG.BILLING_STATUS.INVOICED]: 0,
      [CONFIG.BILLING_STATUS.CLOSED]: 0,
      [CONFIG.BILLING_STATUS.CANCELLED]: 0
    };

    const amountByStatus = {
      [CONFIG.BILLING_STATUS.DRAFT]: 0,
      [CONFIG.BILLING_STATUS.PENDING]: 0,
      [CONFIG.BILLING_STATUS.INVOICED]: 0,
      [CONFIG.BILLING_STATUS.CLOSED]: 0,
      [CONFIG.BILLING_STATUS.CANCELLED]: 0
    };

    billings.forEach(b => {
      const amt = Number(b.amount) || 0;
      const exp = Number(b.expectedAmount) || 0;

      if (countByStatus[b.status] !== undefined) {
        countByStatus[b.status]++;
        amountByStatus[b.status] += amt;
      }

      if (b.status !== CONFIG.BILLING_STATUS.CANCELLED) {
        totalBilled += amt;
        totalExpected += exp;
      }

      if (b.status === CONFIG.BILLING_STATUS.PENDING || b.status === CONFIG.BILLING_STATUS.DRAFT) {
        pendingAmount += amt;
      } else if (b.status === CONFIG.BILLING_STATUS.INVOICED) {
        invoicedAmount += amt;
      } else if (b.status === CONFIG.BILLING_STATUS.CLOSED) {
        closedAmount += amt;
      }
    });

    const totalVariance = Math.round((totalBilled - totalExpected) * 100) / 100;

    return {
      totalBilled,
      totalExpected,
      totalVariance,
      pendingAmount,
      invoicedAmount,
      closedAmount,
      countByStatus,
      amountByStatus,
      correctionsCount: corrections.length,
      totalBillingRecords: billings.length
    };
  },

  getManagementMetrics() {
    // Reconciles Operations & Finance figures
    const ops = this.getOperationsMetrics();
    const fin = this.getFinanceMetrics();

    return {
      ops,
      fin,
      headline: {
        activeAndDueLeases: ops.activeLeases + ops.dueForReturn,
        overdueCount: ops.overdueLeases,
        totalRevenue: fin.closedAmount + fin.invoicedAmount,
        pendingExposure: fin.pendingAmount,
        assetUtilizationPct: ops.totalAssets > 0 ? Math.round((ops.assetsByStatus[CONFIG.ASSET_STATUS.LEASED] / ops.totalAssets) * 100) : 0
      }
    };
  },

  getUtilizationReport(dateFromStr, dateToStr, filterType = null, filterStatus = null) {
    if (!dateFromStr || !dateToStr) return [];
    const from = new Date(dateFromStr + 'T00:00:00');
    const to = new Date(dateToStr + 'T00:00:00');
    if (to < from) return [];

    const totalDaysInRange = Math.round((to.getTime() - from.getTime()) / (1000 * 60 * 60 * 24)) + 1;
    let assets = Store.list('assets');
    const leases = Store.list('leases');

    if (filterType) assets = assets.filter(a => a.type === filterType);
    if (filterStatus) assets = assets.filter(a => a.status === filterStatus);

    return assets.map(asset => {
      const assetLeases = leases.filter(l => l.assetId === asset.id && l.status !== CONFIG.LEASE_STATUS.DRAFT);
      let leasedDays = 0;

      for (const l of assetLeases) {
        const lStart = new Date(l.startDate + 'T00:00:00');
        const lEnd = new Date(l.endDate + 'T00:00:00');

        const overlapStart = lStart > from ? lStart : from;
        const overlapEnd = lEnd < to ? lEnd : to;

        if (overlapStart <= overlapEnd) {
          const days = Math.round((overlapEnd.getTime() - overlapStart.getTime()) / (1000 * 60 * 60 * 24)) + 1;
          leasedDays += days;
        }
      }

      leasedDays = Math.min(leasedDays, totalDaysInRange);
      const availableDays = Math.max(0, totalDaysInRange - leasedDays);
      const utilizationPct = totalDaysInRange > 0 ? Math.round((leasedDays / totalDaysInRange) * 1000) / 10 : 0;

      return {
        assetId: asset.id,
        assetName: asset.name,
        type: asset.type,
        serialNumber: asset.serialNumber,
        status: asset.status,
        leasedDays,
        availableDays,
        totalDays: totalDaysInRange,
        utilizationPct
      };
    });
  }
};
