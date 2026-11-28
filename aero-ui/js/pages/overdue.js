import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { LeaseService } from '../services/lease-service.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { formatDateDisplay, getTodayDate } from '../core/clock.js';
import { exportToCSV } from '../ui/export.js';

export function init(root, { router }) {
  const container = root.querySelector('#overdue-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Overdue Leases',
    subtitle: 'Expired active contracts requiring return enforcement or legal renewal (US-18)',
    actions: [
      {
        label: 'Export CSV',
        class: 'btn-outline',
        onClick: () => {
          const list = getOverdueList();
          exportToCSV('overdue-leases', ['Lease ID', 'Customer', 'Asset', 'End Date', 'Days Overdue'], list.map(l => [
            l.id, l.customerName, l.assetName, l.endDate, l.daysOverdue
          ]));
        }
      }
    ]
  });
  container.appendChild(header);

  let searchTerm = '';

  const filterBar = createFilterBar({
    onSearch: (term) => {
      searchTerm = term.toLowerCase();
      applyFilters();
    }
  });
  container.appendChild(filterBar);

  const columns = [
    { key: 'id', label: 'Lease ID', sortable: true },
    { key: 'customerName', label: 'Customer', sortable: true },
    { key: 'assetName', label: 'Asset Frame / Serial', sortable: true },
    { key: 'endDate', label: 'Contract End Date', sortable: true, render: (val) => formatDateDisplay(val) },
    {
      key: 'daysOverdue',
      label: 'Days Overdue',
      sortable: true,
      render: (val) => {
        const span = document.createElement('span');
        span.style.color = 'var(--color-danger)';
        span.style.fontWeight = '700';
        span.textContent = `⚠️ ${val} days`;
        return span;
      }
    },
    {
      key: 'status',
      label: 'Status',
      render: (val) => createBadge(val)
    },
    {
      key: 'actions',
      label: 'Action',
      render: (_, row) => {
        const btn = document.createElement('button');
        btn.className = 'btn btn-sm btn-danger';
        btn.textContent = 'Inspect / Close';
        btn.addEventListener('click', () => router.navigate(`/lease-detail?id=${row.id}`));
        return btn;
      }
    }
  ];

  function getOverdueList() {
    LeaseService.refreshAllStatuses();
    const today = getTodayDate();
    const leases = Store.list('leases').filter(l => {
      if (l.status === CONFIG.LEASE_STATUS.CLOSED) return false;
      const endDate = new Date(l.endDate + 'T00:00:00');
      // Only include if status is Overdue AND contract end date has genuinely passed
      return l.status === CONFIG.LEASE_STATUS.OVERDUE && endDate < today;
    });
    const customers = Store.list('customers');
    const assets = Store.list('assets');

    return leases.map(l => {
      const c = customers.find(item => item.id === l.customerId);
      const a = assets.find(item => item.id === l.assetId);
      const endDate = new Date(l.endDate + 'T00:00:00');
      const daysOverdue = Math.max(1, Math.ceil((today.getTime() - endDate.getTime()) / (1000 * 60 * 60 * 24)));

      return {
        ...l,
        customerName: c ? c.name : l.customerId,
        assetName: a ? `${a.name} (${a.serialNumber})` : l.assetId,
        daysOverdue
      };
    });
  }

  let table = null;

  function applyFilters() {
    let list = getOverdueList();
    if (searchTerm) {
      list = list.filter(l =>
        l.id.toLowerCase().includes(searchTerm) ||
        l.customerName.toLowerCase().includes(searchTerm) ||
        l.assetName.toLowerCase().includes(searchTerm)
      );
    }

    if (!table) {
      table = createDataTable({ columns, data: list, emptyMessage: 'No overdue leases found. All active contracts are current.' });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  applyFilters();
}
