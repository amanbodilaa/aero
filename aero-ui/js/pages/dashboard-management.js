import { Metrics } from '../services/metrics.js';
import { createPageHeader } from '../ui/layout.js';
import { createDonutChart, createBarChart } from '../ui/charts.js';
import { formatCurrency } from '../core/clock.js';
import { triggerPrint } from '../ui/export.js';

export function init(root, { router }) {
  const container = root.querySelector('#mgmt-dashboard-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Executive Management Dashboard',
    subtitle: 'Consolidated cross-functional operational & financial performance (US-30 - Reconciled)',
    actions: [
      {
        label: '🖨️ Print / PDF Report',
        class: 'btn-outline',
        onClick: () => triggerPrint()
      }
    ]
  });
  container.appendChild(header);

  // Reconciliation Rule: Figures obtained directly from Metrics service
  const mgmt = Metrics.getManagementMetrics();

  const kpis = document.createElement('div');
  kpis.className = 'kpi-grid';
  kpis.innerHTML = `
    <div class="kpi-card" id="kpi-mgt-active">
      <div class="kpi-title">Active & Due Leases</div>
      <div class="kpi-value">${mgmt.headline.activeAndDueLeases}</div>
      <div class="kpi-subtitle">Ops Dashboard Match</div>
    </div>

    <div class="kpi-card" id="kpi-mgt-overdue">
      <div class="kpi-title">Overdue At-Risk Contracts</div>
      <div class="kpi-value" style="color: var(--color-danger);">${mgmt.headline.overdueCount}</div>
      <div class="kpi-subtitle">Immediate resolution required</div>
    </div>

    <div class="kpi-card" id="kpi-mgt-revenue">
      <div class="kpi-title">Recognized Revenue (Closed + Invoiced)</div>
      <div class="kpi-value" style="color: var(--color-success);">${formatCurrency(mgmt.headline.totalRevenue)}</div>
      <div class="kpi-subtitle">Finance Dashboard Match</div>
    </div>

    <div class="kpi-card" id="kpi-mgt-util">
      <div class="kpi-title">Fleet Deployment Rate</div>
      <div class="kpi-value">${mgmt.headline.assetUtilizationPct}%</div>
      <div class="kpi-subtitle">${mgmt.ops.assetsByStatus['Leased']} of ${mgmt.ops.totalAssets} assets deployed</div>
    </div>
  `;
  container.appendChild(kpis);

  kpis.querySelector('#kpi-mgt-active').addEventListener('click', () => router.navigate('/leases'));
  kpis.querySelector('#kpi-mgt-overdue').addEventListener('click', () => router.navigate('/overdue'));
  kpis.querySelector('#kpi-mgt-revenue').addEventListener('click', () => router.navigate('/billing'));
  kpis.querySelector('#kpi-mgt-util').addEventListener('click', () => router.navigate('/utilization'));

  const chartsGrid = document.createElement('div');
  chartsGrid.className = 'charts-grid';

  // Overview Panel 1: Operations reconciliation
  const opsCard = document.createElement('div');
  opsCard.className = 'card';
  opsCard.innerHTML = `
    <div class="card-header"><h3 class="card-title">Operational Contract Overview</h3></div>
    <div class="card-body">
      <table class="data-table">
        <tr><th>Active Contracts</th><td><strong>${mgmt.ops.activeLeases}</strong></td></tr>
        <tr><th>Contracts Nearing Expiry (30d)</th><td><span style="color: var(--color-warning); font-weight: 700;">${mgmt.ops.dueForReturn}</span></td></tr>
        <tr><th>Overdue Contracts</th><td><span style="color: var(--color-danger); font-weight: 700;">${mgmt.ops.overdueLeases}</span></td></tr>
        <tr><th>Total Fleet Assets</th><td>${mgmt.ops.totalAssets}</td></tr>
        <tr><th>Available Equipment</th><td><span class="badge badge-active">${mgmt.ops.assetsByStatus['Available']}</span></td></tr>
      </table>
    </div>
  `;
  chartsGrid.appendChild(opsCard);

  // Overview Panel 2: Financial reconciliation
  const finCard = document.createElement('div');
  finCard.className = 'card';
  finCard.innerHTML = `
    <div class="card-header"><h3 class="card-title">Financial Performance Overview</h3></div>
    <div class="card-body">
      <table class="data-table">
        <tr><th>Total Contract Billed</th><td><strong>${formatCurrency(mgmt.fin.totalBilled)}</strong></td></tr>
        <tr><th>Expected Agreement Amount</th><td>${formatCurrency(mgmt.fin.totalExpected)}</td></tr>
        <tr><th>Variance Exposure</th><td><span style="color: ${mgmt.fin.totalVariance !== 0 ? 'var(--color-danger)' : 'inherit'}; font-weight: 700;">${formatCurrency(mgmt.fin.totalVariance)}</span></td></tr>
        <tr><th>Pending / Uninvoiced Exposure</th><td><span style="color: var(--color-warning); font-weight: 700;">${formatCurrency(mgmt.fin.pendingAmount)}</span></td></tr>
        <tr><th>Audited Adjustments</th><td>${mgmt.fin.correctionsCount}</td></tr>
      </table>
    </div>
  `;
  chartsGrid.appendChild(finCard);

  container.appendChild(chartsGrid);
}
