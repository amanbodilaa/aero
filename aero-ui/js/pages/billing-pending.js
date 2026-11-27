import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { createPageHeader } from '../ui/layout.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { formatDateDisplay, formatCurrency, getTodayDate } from '../core/clock.js';
import { exportToCSV } from '../ui/export.js';

export function init(root, { router }) {
  const container = root.querySelector('#pending-billing-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Pending & Incomplete Billing',
    subtitle: 'Unbilled, draft, or pending invoice cycles requiring finance action (US-27)',
    actions: [
      {
        label: 'Export Pending CSV',
        class: 'btn-outline',
        onClick: () => {
          const list = getPendingList();
          exportToCSV('pending-billing', ['Billing ID', 'Lease ID', 'Period', 'Amount', 'Status', 'Days Pending'], list.map(b => [
            b.id, b.leaseId, `${b.periodStart} to ${b.periodEnd}`, b.amount, b.status, b.daysPending
          ]));
        }
      }
    ]
  });
  container.appendChild(header);

  function getPendingList() {
    const billings = Store.list('billing').filter(b => b.status === CONFIG.BILLING_STATUS.DRAFT || b.status === CONFIG.BILLING_STATUS.PENDING);
    const today = getTodayDate();

    return billings.map(b => {
      const bDate = new Date((b.billingDate || b.periodEnd) + 'T00:00:00');
      const daysPending = Math.max(0, Math.ceil((today.getTime() - bDate.getTime()) / (1000 * 60 * 60 * 24)));
      return {
        ...b,
        daysPending
      };
    });
  }

  const columns = [
    { key: 'id', label: 'Billing ID', sortable: true },
    {
      key: 'leaseId',
      label: 'Lease Contract',
      sortable: true,
      render: (val) => `<a href="#/lease-detail?id=${val}"><strong>${val}</strong></a>`
    },
    {
      key: 'period',
      label: 'Billing Cycle',
      render: (_, row) => `${formatDateDisplay(row.periodStart)} &rarr; ${formatDateDisplay(row.periodEnd)}`
    },
    {
      key: 'amount',
      label: 'Invoice Amount',
      sortable: true,
      render: (val) => `<strong>${formatCurrency(val)}</strong>`
    },
    {
      key: 'daysPending',
      label: 'Ageing / Days Pending',
      sortable: true,
      render: (val) => `<span style="font-weight: 700; color: ${val > 30 ? 'var(--color-danger)' : 'var(--color-warning)'}">${val} days</span>`
    },
    {
      key: 'status',
      label: 'Current Status',
      render: (val) => createBadge(val)
    },
    {
      key: 'actions',
      label: 'Action',
      render: (_, row) => {
        const btn = document.createElement('button');
        btn.className = 'btn btn-sm btn-outline';
        btn.textContent = 'Open Registry';
        btn.addEventListener('click', () => router.navigate('/billing'));
        return btn;
      }
    }
  ];

  const table = createDataTable({
    columns,
    data: getPendingList(),
    emptyMessage: 'No pending or draft billing records. All financial cycles are current.'
  });
  container.appendChild(table.element);
}
