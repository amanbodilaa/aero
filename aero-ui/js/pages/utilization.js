import { CONFIG } from '../core/config.js';
import { Metrics } from '../services/metrics.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { exportToCSV, triggerPrint } from '../ui/export.js';

export function init(root) {
  const container = root.querySelector('#utilization-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Asset Utilization Report',
    subtitle: 'Fleet deployment ratio: Leased Days ÷ Available Days within analysis window (US-21)',
    actions: [
      {
        label: 'Excel (CSV)',
        class: 'btn-outline',
        onClick: () => {
          const rows = currentResults.map(r => [
            r.assetId, r.assetName, r.type, r.serialNumber, r.leasedDays, r.availableDays, r.totalDays, `${r.utilizationPct}%`
          ]);
          exportToCSV('asset-utilization-report', ['Asset ID', 'Name', 'Type', 'Serial', 'Leased Days', 'Available Days', 'Total Days', 'Utilization %'], rows);
        }
      },
      {
        label: 'Print / PDF',
        class: 'btn-outline',
        onClick: () => triggerPrint()
      }
    ]
  });
  container.appendChild(header);

  let fromDate = '2026-01-01';
  let toDate = '2026-12-31';
  let typeFilter = '';
  let statusFilter = '';
  let currentResults = [];

  const filterBar = createFilterBar({
    controls: [
      {
        label: 'From Date:',
        type: 'date',
        name: 'fromDate',
        value: fromDate,
        max: toDate,
        onChange: (val) => {
          fromDate = val;
          const toIn = container.querySelector('input[name="toDate"]');
          if (toIn) toIn.min = val;
          runReport();
        }
      },
      {
        label: 'To Date:',
        type: 'date',
        name: 'toDate',
        value: toDate,
        min: fromDate,
        onChange: (val) => {
          toDate = val;
          const fromIn = container.querySelector('input[name="fromDate"]');
          if (fromIn) fromIn.max = val;
          runReport();
        }
      },
      {
        label: 'Asset Type:',
        type: 'select',
        options: [{ value: '', label: 'All Types' }, ...CONFIG.ASSET_TYPES.map(t => ({ value: t, label: t }))],
        onChange: (val) => { typeFilter = val; runReport(); }
      },
      {
        label: 'Status:',
        type: 'select',
        options: [{ value: '', label: 'All Statuses' }, ...Object.values(CONFIG.ASSET_STATUS).map(s => ({ value: s, label: s }))],
        onChange: (val) => { statusFilter = val; runReport(); }
      }
    ]
  });
  container.appendChild(filterBar);

  const columns = [
    { key: 'assetId', label: 'Asset ID', sortable: true },
    { key: 'assetName', label: 'Asset Name', sortable: true },
    { key: 'type', label: 'Type', sortable: true },
    { key: 'serialNumber', label: 'Serial Number', sortable: true },
    { key: 'leasedDays', label: 'Leased Days', sortable: true },
    { key: 'availableDays', label: 'Available Days', sortable: true },
    {
      key: 'utilizationPct',
      label: 'Utilization %',
      sortable: true,
      render: (val) => {
        const div = document.createElement('div');
        div.style.display = 'flex';
        div.style.alignItems = 'center';
        div.style.gap = '8px';

        const bar = document.createElement('div');
        bar.style.width = '70px';
        bar.style.height = '8px';
        bar.style.background = '#E2E8F0';
        bar.style.borderRadius = '4px';
        bar.style.overflow = 'hidden';

        const fill = document.createElement('div');
        fill.style.width = `${Math.min(100, val)}%`;
        fill.style.height = '100%';
        fill.style.background = val > 75 ? 'var(--color-success)' : val > 40 ? 'var(--color-accent)' : 'var(--color-warning)';

        bar.appendChild(fill);
        div.appendChild(bar);

        const text = document.createElement('strong');
        text.textContent = `${val}%`;
        div.appendChild(text);

        return div;
      }
    },
    {
      key: 'status',
      label: 'Current Status',
      render: (val) => createBadge(val)
    }
  ];

  let table = null;

  function runReport() {
    currentResults = Metrics.getUtilizationReport(fromDate, toDate, typeFilter, statusFilter);
    if (!table) {
      table = createDataTable({ columns, data: currentResults, emptyMessage: 'No utilization data available for selected period.' });
      container.appendChild(table.element);
    } else {
      table.updateData(currentResults);
    }
  }

  runReport();
}
