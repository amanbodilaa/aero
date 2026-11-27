import { Metrics } from '../services/metrics.js';
import { createPageHeader } from '../ui/layout.js';
import { createBarChart, createDonutChart } from '../ui/charts.js';
import { formatCurrency } from '../core/clock.js';

export function init(root, { router }) {
  const container = root.querySelector('#finance-dashboard-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Finance & Billing Dashboard',
    subtitle: 'Periodic revenue reconciliation, invoice tracking, and variance audit (US-29)'
  });
  container.appendChild(header);

  const fin = Metrics.getFinanceMetrics();

  const kpis = document.createElement('div');
  kpis.className = 'kpi-grid';
  kpis.innerHTML = `
    <div class="kpi-card" id="kpi-fin-billed">
      <div class="kpi-title">Total Active Billed</div>
      <div class="kpi-value">${formatCurrency(fin.totalBilled)}</div>
      <div class="kpi-subtitle">Across all active contracts</div>
    </div>

    <div class="kpi-card" id="kpi-fin-pending">
      <div class="kpi-title">Pending Uncollected</div>
      <div class="kpi-value" style="color: var(--color-warning);">${formatCurrency(fin.pendingAmount)}</div>
      <div class="kpi-subtitle">Draft and pending invoice cycles</div>
    </div>

    <div class="kpi-card" id="kpi-fin-variance">
      <div class="kpi-title">Contract Variance</div>
      <div class="kpi-value" style="color: ${fin.totalVariance !== 0 ? 'var(--color-danger)' : 'var(--color-success)'}">${formatCurrency(fin.totalVariance)}</div>
      <div class="kpi-subtitle">Billed vs expected difference</div>
    </div>

    <div class="kpi-card" id="kpi-fin-corrections">
      <div class="kpi-title">Audited Corrections</div>
      <div class="kpi-value">${fin.correctionsCount}</div>
      <div class="kpi-subtitle">Formal financial adjustments</div>
    </div>
  `;
  container.appendChild(kpis);

  kpis.querySelector('#kpi-fin-billed').addEventListener('click', () => router.navigate('/billing'));
  kpis.querySelector('#kpi-fin-pending').addEventListener('click', () => router.navigate('/billing-pending'));
  kpis.querySelector('#kpi-fin-variance').addEventListener('click', () => router.navigate('/billing'));
  kpis.querySelector('#kpi-fin-corrections').addEventListener('click', () => router.navigate('/billing'));

  const chartsGrid = document.createElement('div');
  chartsGrid.className = 'charts-grid';

  // Bar Chart: Billed Amounts by Status
  const barCard = document.createElement('div');
  barCard.className = 'card';
  barCard.innerHTML = `<div class="card-header"><h3 class="card-title">Billed Volume by Invoice Lifecycle Status</h3></div><div class="card-body chart-container" id="status-bar-slot"></div>`;

  const barChart = createBarChart([
    { label: 'Draft', value: fin.amountByStatus['Draft'], displayValue: formatCurrency(fin.amountByStatus['Draft']), color: '#94A3B8' },
    { label: 'Pending', value: fin.amountByStatus['Pending'], displayValue: formatCurrency(fin.amountByStatus['Pending']), color: 'var(--color-warning)' },
    { label: 'Invoiced', value: fin.amountByStatus['Invoiced'], displayValue: formatCurrency(fin.amountByStatus['Invoiced']), color: 'var(--color-accent)' },
    { label: 'Closed', value: fin.amountByStatus['Closed'], displayValue: formatCurrency(fin.amountByStatus['Closed']), color: 'var(--color-success)' },
    { label: 'Cancelled', value: fin.amountByStatus['Cancelled'], displayValue: formatCurrency(fin.amountByStatus['Cancelled']), color: 'var(--color-danger)' }
  ]);
  barCard.querySelector('#status-bar-slot').appendChild(barChart);
  chartsGrid.appendChild(barCard);

  // Donut: Record Count Distribution
  const donutCard = document.createElement('div');
  donutCard.className = 'card';
  donutCard.innerHTML = `<div class="card-header"><h3 class="card-title">Invoice Count Distribution</h3></div><div class="card-body chart-container" id="count-donut-slot"></div>`;

  const countDonut = createDonutChart([
    { label: 'Draft', value: fin.countByStatus['Draft'], color: '#94A3B8' },
    { label: 'Pending', value: fin.countByStatus['Pending'], color: 'var(--color-warning)' },
    { label: 'Invoiced', value: fin.countByStatus['Invoiced'], color: 'var(--color-accent)' },
    { label: 'Closed', value: fin.countByStatus['Closed'], color: 'var(--color-success)' },
    { label: 'Cancelled', value: fin.countByStatus['Cancelled'], color: 'var(--color-danger)' }
  ]);
  donutCard.querySelector('#count-donut-slot').appendChild(countDonut);
  chartsGrid.appendChild(donutCard);

  container.appendChild(chartsGrid);
}
