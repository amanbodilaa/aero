import { Metrics } from '../services/metrics.js';
import { createPageHeader } from '../ui/layout.js';
import { createDonutChart } from '../ui/charts.js';

export function init(root, { router }) {
  const container = root.querySelector('#ops-dashboard-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Operations Command Dashboard',
    subtitle: 'Fleet deployment, active contract lifecycle, and equipment allocation (US-28)'
  });
  container.appendChild(header);

  const m = Metrics.getOperationsMetrics();

  const kpis = document.createElement('div');
  kpis.className = 'kpi-grid';
  kpis.innerHTML = `
    <div class="kpi-card" id="kpi-active-leases">
      <div class="kpi-title">Active Fleet Leases</div>
      <div class="kpi-value">${m.activeLeases}</div>
      <div class="kpi-subtitle">In regular flight & charter service</div>
    </div>

    <div class="kpi-card" id="kpi-due-leases">
      <div class="kpi-title">Due For Return (30 Days)</div>
      <div class="kpi-value" style="color: var(--color-warning);">${m.dueForReturn}</div>
      <div class="kpi-subtitle">Return inspection required soon</div>
    </div>

    <div class="kpi-card" id="kpi-overdue-leases">
      <div class="kpi-title">Overdue Leases</div>
      <div class="kpi-value" style="color: var(--color-danger);">${m.overdueLeases}</div>
      <div class="kpi-subtitle">Immediate intervention needed</div>
    </div>

    <div class="kpi-card" id="kpi-total-assets">
      <div class="kpi-title">Total Fleet Assets</div>
      <div class="kpi-value">${m.totalAssets}</div>
      <div class="kpi-subtitle">Aircraft, engines & avionics</div>
    </div>
  `;
  container.appendChild(kpis);

  // Drilldowns
  kpis.querySelector('#kpi-active-leases').addEventListener('click', () => router.navigate('/leases'));
  kpis.querySelector('#kpi-due-leases').addEventListener('click', () => router.navigate('/leases'));
  kpis.querySelector('#kpi-overdue-leases').addEventListener('click', () => router.navigate('/overdue'));
  kpis.querySelector('#kpi-total-assets').addEventListener('click', () => router.navigate('/assets'));

  const chartsGrid = document.createElement('div');
  chartsGrid.className = 'charts-grid';

  // Donut 1: Assets by Status
  const assetCard = document.createElement('div');
  assetCard.className = 'card';
  assetCard.innerHTML = `<div class="card-header"><h3 class="card-title">Fleet Asset Availability Breakdown</h3></div><div class="card-body chart-container" id="asset-donut-slot"></div>`;

  const assetDonut = createDonutChart([
    { label: 'Available', value: m.assetsByStatus['Available'] || 0, color: 'var(--color-success)' },
    { label: 'Leased', value: m.assetsByStatus['Leased'] || 0, color: 'var(--color-info)' },
    { label: 'Under Maintenance', value: m.assetsByStatus['Under Maintenance'] || 0, color: 'var(--color-warning)' },
    { label: 'Retired', value: m.assetsByStatus['Retired'] || 0, color: '#94A3B8' }
  ]);
  assetCard.querySelector('#asset-donut-slot').appendChild(assetDonut);
  chartsGrid.appendChild(assetCard);

  // Donut 2: Leases by Lifecycle Status
  const leaseCard = document.createElement('div');
  leaseCard.className = 'card';
  leaseCard.innerHTML = `<div class="card-header"><h3 class="card-title">Lease Lifecycle Distribution</h3></div><div class="card-body chart-container" id="lease-donut-slot"></div>`;

  const leaseDonut = createDonutChart([
    { label: 'Active', value: m.activeLeases, color: 'var(--color-success)' },
    { label: 'Due for Return', value: m.dueForReturn, color: 'var(--color-warning)' },
    { label: 'Overdue', value: m.overdueLeases, color: 'var(--color-danger)' },
    { label: 'Closed', value: m.closedLeases, color: '#64748B' },
    { label: 'Draft', value: m.draftLeases, color: '#94A3B8' }
  ]);
  leaseCard.querySelector('#lease-donut-slot').appendChild(leaseDonut);
  chartsGrid.appendChild(leaseCard);

  container.appendChild(chartsGrid);
}
