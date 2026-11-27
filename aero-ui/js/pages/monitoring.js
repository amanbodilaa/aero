import { Store } from '../core/store.js';
import { MonitorService } from '../services/monitor.js';
import { createPageHeader } from '../ui/layout.js';
import { formatDateDisplay } from '../core/clock.js';
import { Toast } from '../ui/toast.js';

export function init(root) {
  const container = root.querySelector('#monitoring-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Platform System Health & Monitoring',
    subtitle: 'Runtime telemetry, error logs, service downtime, and SLA availability % (US-32)',
    actions: [
      {
        label: '⚡ Simulate Test Error',
        class: 'btn-outline-danger',
        onClick: () => {
          MonitorService.logError('ManualSimulation', 'Warning', 'Simulated system health telemetry ping');
          Toast.warning('Simulation error logged.');
          renderView();
        }
      }
    ]
  });
  container.appendChild(header);

  function renderView() {
    const existing = container.querySelector('.monitoring-content');
    if (existing) existing.remove();

    const content = document.createElement('div');
    content.className = 'monitoring-content';

    const avail = MonitorService.calculateAvailability(30);

    const kpis = document.createElement('div');
    kpis.className = 'kpi-grid';
    kpis.innerHTML = `
      <div class="kpi-card">
        <div class="kpi-title">30-Day Platform SLA Availability</div>
        <div class="kpi-value" style="color: var(--color-success);">${avail.availabilityPct}%</div>
        <div class="kpi-subtitle">Target: 99.5% uptime</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-title">Total Recorded Downtime</div>
        <div class="kpi-value">${avail.downtimeMinutes} min</div>
        <div class="kpi-subtitle">Across 3 maintenance & failover events</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-title">Telemetry Error Events</div>
        <div class="kpi-value">${Store.list('error_logs').length}</div>
        <div class="kpi-subtitle">System log captures</div>
      </div>
    `;
    content.appendChild(kpis);

    // Downtime Events Table
    const downtimeEvents = Store.list('downtime_events');
    const dwnCard = document.createElement('div');
    dwnCard.className = 'card mb-4';
    dwnCard.style.marginBottom = '24px';
    dwnCard.innerHTML = `
      <div class="card-header"><h3 class="card-title">Service Interruption & Downtime Incidents</h3></div>
      <div class="card-body">
        <table class="data-table">
          <thead><tr><th>Event ID</th><th>Incident Window</th><th>Duration</th><th>Root Cause / Engineering Note</th></tr></thead>
          <tbody>
            ${downtimeEvents.map(d => `
              <tr>
                <td><strong>${d.id}</strong></td>
                <td>${formatDateDisplay(d.start.split('T')[0])} (${d.start.split('T')[1].substring(0,5)} &rarr; ${d.end.split('T')[1].substring(0,5)})</td>
                <td><span class="badge badge-due">${d.durationMinutes} minutes</span></td>
                <td>${d.note}</td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;
    content.appendChild(dwnCard);

    // Error Log Table
    const errorLogs = Store.list('error_logs');
    const errCard = document.createElement('div');
    errCard.className = 'card';
    errCard.innerHTML = `
      <div class="card-header"><h3 class="card-title">Recent System Error & Telemetry Logs</h3></div>
      <div class="card-body">
        <table class="data-table">
          <thead><tr><th>Timestamp</th><th>Module</th><th>Severity</th><th>Diagnostic Message</th></tr></thead>
          <tbody>
            ${errorLogs.map(e => `
              <tr>
                <td>${formatDateDisplay(e.timestamp.split('T')[0])} ${e.timestamp.split('T')[1].substring(0,8)}</td>
                <td><code>${e.module}</code></td>
                <td><span class="badge ${e.severity === 'Critical' ? 'badge-danger' : e.severity === 'Error' ? 'badge-danger' : e.severity === 'Warning' ? 'badge-due' : 'badge-info'}">${e.severity}</span></td>
                <td>${e.message}</td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;
    content.appendChild(errCard);

    container.appendChild(content);
  }

  renderView();
}
