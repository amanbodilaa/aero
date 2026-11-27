import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { formatDateDisplay } from '../core/clock.js';
import { LeaseService } from '../services/lease-service.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';

export function init(root, { user, router }) {
  const container = root.querySelector('#leases-view-container');
  container.innerHTML = '';

  const editable = canEdit('leases', user.role);

  const header = createPageHeader({
    title: 'Lease Contracts',
    subtitle: 'Asset leases, contract lifecycle, renewal milestones and status (US-12, US-17)',
    actions: editable ? [
      {
        label: '+ New Lease',
        class: 'btn-primary',
        onClick: () => router.navigate('/lease-form')
      }
    ] : []
  });
  container.appendChild(header);

  let searchTerm = '';
  let statusFilter = '';

  const filterBar = createFilterBar({
    onSearch: (term) => {
      searchTerm = term.toLowerCase();
      applyFilters();
    },
    controls: [
      {
        label: 'Status:',
        type: 'select',
        options: [
          { value: '', label: 'All Statuses' },
          ...Object.values(CONFIG.LEASE_STATUS).map(s => ({ value: s, label: s }))
        ],
        onChange: (val) => {
          statusFilter = val;
          applyFilters();
        }
      }
    ]
  });
  container.appendChild(filterBar);

  const columns = [
    { key: 'id', label: 'Lease ID', sortable: true },
    {
      key: 'customerId',
      label: 'Customer',
      sortable: true,
      render: (val) => {
        const c = Store.get('customers', val);
        return c ? c.name : val;
      }
    },
    {
      key: 'assetId',
      label: 'Asset',
      sortable: true,
      render: (val) => {
        const a = Store.get('assets', val);
        return a ? `${a.name} (${a.serialNumber})` : val;
      }
    },
    {
      key: 'startDate',
      label: 'Start Date',
      sortable: true,
      render: (val) => formatDateDisplay(val)
    },
    {
      key: 'endDate',
      label: 'End Date',
      sortable: true,
      render: (val) => formatDateDisplay(val)
    },
    {
      key: 'duration',
      label: 'Duration',
      render: (_, row) => {
        const dur = LeaseService.calculateDuration(row.startDate, row.endDate);
        return dur ? dur.text : '-';
      }
    },
    {
      key: 'status',
      label: 'Status',
      sortable: true,
      render: (val) => createBadge(val)
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (_, row) => {
        const div = document.createElement('div');
        div.style.display = 'flex';
        div.style.gap = '6px';

        const btn = document.createElement('button');
        btn.className = 'btn btn-sm btn-outline';
        btn.textContent = 'View Details';
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          router.navigate(`/lease-detail?id=${row.id}`);
        });
        div.appendChild(btn);

        if (editable) {
          const deleteBtn = document.createElement('button');
          const isDraft = row.status === CONFIG.LEASE_STATUS.DRAFT;
          const isClosed = row.status === CONFIG.LEASE_STATUS.CLOSED;

          deleteBtn.className = 'btn btn-sm btn-outline-danger';
          deleteBtn.textContent = 'Delete';

          if (!isDraft && !isClosed) {
            // Active, Due for Return, and Overdue leases cannot be deleted
            deleteBtn.disabled = true;
            deleteBtn.title = 'Active or in-progress leases cannot be deleted. Must be returned and closed first.';
          } else {
            deleteBtn.addEventListener('click', async (e) => {
              e.stopPropagation();
              const confirmed = await Modal.confirm({
                title: `Delete Lease ${row.id}`,
                message: `Are you sure you want to delete ${isDraft ? 'draft' : 'closed'} lease ${row.id}?`,
                confirmText: 'Delete Lease',
                confirmClass: 'btn-danger'
              });

              if (confirmed) {
                // Remove associated charges
                Store.list('charges').filter(c => c.leaseId === row.id).forEach(c => {
                  Store.delete('charges', c.id, `Cleaned up from deleted lease ${row.id}`);
                });
                Store.delete('leases', row.id, `Deleted ${isDraft ? 'draft' : 'closed'} lease`);
                Toast.success(`Lease ${row.id} deleted.`);
                applyFilters();
              }
            });
          }
          div.appendChild(deleteBtn);
        }

        return div;
      }
    }
  ];

  let table = null;

  function applyFilters() {
    let list = Store.list('leases');
    const customers = Store.list('customers');
    const assets = Store.list('assets');

    if (searchTerm) {
      list = list.filter(l => {
        const c = customers.find(item => item.id === l.customerId);
        const a = assets.find(item => item.id === l.assetId);
        return l.id.toLowerCase().includes(searchTerm) ||
          (c && c.name.toLowerCase().includes(searchTerm)) ||
          (a && a.name.toLowerCase().includes(searchTerm)) ||
          (a && a.serialNumber.toLowerCase().includes(searchTerm));
      });
    }

    if (statusFilter) {
      list = list.filter(l => l.status === statusFilter);
    }

    if (!table) {
      table = createDataTable({
        columns,
        data: list,
        onRowClick: (row) => router.navigate(`/lease-detail?id=${row.id}`)
      });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  applyFilters();
}
