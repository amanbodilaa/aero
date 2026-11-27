import { Store } from '../core/store.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { formatDateDisplay } from '../core/clock.js';
import { exportToCSV } from '../ui/export.js';

export function init(root) {
  const container = root.querySelector('#audit-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'System Audit & Governance Registry',
    subtitle: 'Immutable record of user actions, role changes, route blocks, and financial modifications (US-31)',
    actions: [
      {
        label: 'Export Audit Log (CSV)',
        class: 'btn-outline',
        onClick: () => {
          const list = Store.list('audits');
          exportToCSV('audit-registry', ['Audit ID', 'Timestamp', 'User', 'Role', 'Action', 'Entity', 'Target ID', 'Reason'], list.map(a => [
            a.id, a.timestamp, a.userName, a.role, a.action, a.entityType, a.entityId, a.reason
          ]));
        }
      }
    ]
  });
  container.appendChild(header);

  let searchTerm = '';
  let entityFilter = '';
  let actionFilter = '';

  const filterBar = createFilterBar({
    onSearch: (term) => {
      searchTerm = term.toLowerCase();
      applyFilters();
    },
    controls: [
      {
        label: 'Action:',
        type: 'select',
        options: [
          { value: '', label: 'All Actions' },
          { value: 'LOGIN_SUCCESS', label: 'LOGIN_SUCCESS' },
          { value: 'CREATE', label: 'CREATE' },
          { value: 'UPDATE', label: 'UPDATE' },
          { value: 'DOWNLOAD', label: 'DOWNLOAD' },
          { value: 'ACCESS_DENIED', label: 'ACCESS_DENIED' },
          { value: 'ROLE_SWITCH', label: 'ROLE_SWITCH' }
        ],
        onChange: (val) => { actionFilter = val; applyFilters(); }
      },
      {
        label: 'Entity:',
        type: 'select',
        options: [
          { value: '', label: 'All Entities' },
          { value: 'leases', label: 'Leases' },
          { value: 'billing', label: 'Billing' },
          { value: 'users', label: 'Users' },
          { value: 'assets', label: 'Assets' },
          { value: 'customers', label: 'Customers' },
          { value: 'documents', label: 'Documents' }
        ],
        onChange: (val) => { entityFilter = val; applyFilters(); }
      }
    ]
  });
  container.appendChild(filterBar);

  const retentionNotice = document.createElement('div');
  retentionNotice.className = 'card p-3 mb-4';
  retentionNotice.style.background = '#F8FAFC';
  retentionNotice.style.fontSize = '12px';
  retentionNotice.style.color = 'var(--color-text-muted)';
  retentionNotice.style.padding = '10px var(--space-4)';
  retentionNotice.style.marginBottom = '16px';
  retentionNotice.innerHTML = `ℹ️ <strong>Governance Notice:</strong> Audit entries are append-only and cannot be altered or removed. Retention policy: 7 years compliance minimum.`;
  container.appendChild(retentionNotice);

  const columns = [
    { key: 'id', label: 'Audit ID', sortable: true },
    {
      key: 'timestamp',
      label: 'Timestamp',
      sortable: true,
      render: (val, row) => `${formatDateDisplay(row.displayDate)} ${val ? val.split('T')[1].substring(0, 8) : ''}`
    },
    { key: 'userName', label: 'User', sortable: true },
    {
      key: 'role',
      label: 'Role',
      sortable: true,
      render: (val) => `<span class="badge badge-info">${val}</span>`
    },
    {
      key: 'action',
      label: 'Action',
      sortable: true,
      render: (val) => {
        let cls = 'badge-info';
        if (val === 'ACCESS_DENIED') cls = 'badge-danger';
        else if (val === 'CREATE') cls = 'badge-active';
        else if (val === 'UPDATE') cls = 'badge-due';
        return `<span class="badge ${cls}">${val}</span>`;
      }
    },
    { key: 'entityType', label: 'Entity', sortable: true },
    { key: 'entityId', label: 'Target ID', sortable: true },
    { key: 'reason', label: 'Justification / Audit Remarks' }
  ];

  let table = null;

  function applyFilters() {
    let list = Store.list('audits');
    if (searchTerm) {
      list = list.filter(a =>
        a.id.toLowerCase().includes(searchTerm) ||
        a.userName.toLowerCase().includes(searchTerm) ||
        (a.reason && a.reason.toLowerCase().includes(searchTerm)) ||
        a.entityId.toLowerCase().includes(searchTerm)
      );
    }
    if (actionFilter) list = list.filter(a => a.action === actionFilter);
    if (entityFilter) list = list.filter(a => a.entityType === entityFilter);

    if (!table) {
      table = createDataTable({ columns, data: list, pageSize: 15 });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  applyFilters();
}
