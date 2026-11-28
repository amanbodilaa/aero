import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { formatDateDisplay, formatCurrency, getTodayDateString } from '../core/clock.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors } from '../ui/form.js';

export function init(root, { user }) {
  const container = root.querySelector('#assets-view-container');
  container.innerHTML = '';

  const editable = canEdit('assets', user.role);

  const header = createPageHeader({
    title: 'Asset Inventory',
    subtitle: 'Fleet equipment, serial tracking, and operational statuses (US-09, US-10)',
    actions: editable ? [
      {
        label: '+ New Asset',
        class: 'btn-primary',
        onClick: () => openAssetModal()
      }
    ] : []
  });
  container.appendChild(header);

  let searchTerm = '';
  let statusFilter = '';
  let typeFilter = '';

  const filterBar = createFilterBar({
    onSearch: (term) => {
      searchTerm = term.toLowerCase();
      applyFilters();
    },
    controls: [
      {
        label: 'Type:',
        type: 'select',
        options: [
          { value: '', label: 'All Types' },
          ...CONFIG.ASSET_TYPES.map(t => ({ value: t, label: t }))
        ],
        onChange: (val) => {
          typeFilter = val;
          applyFilters();
        }
      },
      {
        label: 'Status:',
        type: 'select',
        options: [
          { value: '', label: 'All Statuses' },
          ...Object.values(CONFIG.ASSET_STATUS).map(s => ({ value: s, label: s }))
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
    { key: 'id', label: 'Asset ID', sortable: true },
    { key: 'name', label: 'Asset Name', sortable: true },
    { key: 'type', label: 'Type', sortable: true },
    { key: 'serialNumber', label: 'Serial Number', sortable: true },
    {
      key: 'acquisitionDate',
      label: 'Acquisition Date',
      sortable: true,
      render: (val) => formatDateDisplay(val)
    },
    {
      key: 'defaultRate',
      label: 'Default Lease Rate',
      sortable: true,
      render: (val, row) => val ? `<strong>${formatCurrency(val)}</strong> <span class="text-muted" style="font-size: 11px;">/${row.defaultFrequency === 'Daily' ? 'day' : 'mo'}</span>` : '<span class="text-muted">-</span>'
    },
    {
      key: 'status',
      label: 'Status',
      sortable: true,
      render: (val) => createBadge(val)
    }
  ];

  if (editable) {
    columns.push({
      key: 'actions',
      label: 'Actions',
      render: (_, row) => {
        const div = document.createElement('div');
        div.style.display = 'flex';
        div.style.gap = '6px';

        const leases = Store.list('leases');
        const activeLease = leases.find(l => l.assetId === row.id && (
          l.status === CONFIG.LEASE_STATUS.ACTIVE ||
          l.status === CONFIG.LEASE_STATUS.DUE_FOR_RETURN ||
          l.status === CONFIG.LEASE_STATUS.OVERDUE
        ));
        const hasAnyLease = leases.some(l => l.assetId === row.id);

        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline';
        editBtn.textContent = 'Edit';
        if (activeLease) {
          editBtn.disabled = true;
          editBtn.title = `Asset is attached to active lease ${activeLease.id} and cannot be modified until the lease is closed.`;
        } else {
          editBtn.addEventListener('click', () => openAssetModal(row));
        }
        div.appendChild(editBtn);

        const deleteBtn = document.createElement('button');
        deleteBtn.className = 'btn btn-sm btn-outline-danger';
        deleteBtn.textContent = 'Delete';
        if (activeLease) {
          deleteBtn.disabled = true;
          deleteBtn.title = `Asset is attached to active lease ${activeLease.id} and cannot be deleted.`;
        } else if (hasAnyLease) {
          deleteBtn.disabled = true;
          deleteBtn.title = 'Asset cannot be deleted because contracted leases reference this asset.';
        } else {
          deleteBtn.addEventListener('click', async () => {
            const confirmed = await Modal.confirm({
              title: `Delete Asset ${row.name}`,
              message: `Are you sure you want to delete "${row.name}" (${row.serialNumber})? This will permanently remove the asset from fleet inventory.`,
              confirmText: 'Delete Asset',
              confirmClass: 'btn-danger'
            });
            if (confirmed) {
              Store.delete('assets', row.id, `Deleted asset ${row.name} (${row.serialNumber})`);
              Toast.success(`Asset ${row.name} deleted.`);
              applyFilters();
            }
          });
        }
        div.appendChild(deleteBtn);

        return div;
      }
    });
  }

  let table = null;

  function applyFilters() {
    let list = Store.list('assets');
    if (searchTerm) {
      list = list.filter(a =>
        a.name.toLowerCase().includes(searchTerm) ||
        a.id.toLowerCase().includes(searchTerm) ||
        a.serialNumber.toLowerCase().includes(searchTerm)
      );
    }
    if (typeFilter) {
      list = list.filter(a => a.type === typeFilter);
    }
    if (statusFilter) {
      list = list.filter(a => a.status === statusFilter);
    }

    if (!table) {
      table = createDataTable({ columns, data: list });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  function openAssetModal(existing = null) {
    const isEdit = !!existing;

    // Check if asset has active leases
    const leases = Store.list('leases');
    const hasActiveLease = isEdit && leases.some(l => l.assetId === existing.id && (
      l.status === CONFIG.LEASE_STATUS.ACTIVE ||
      l.status === CONFIG.LEASE_STATUS.DUE_FOR_RETURN ||
      l.status === CONFIG.LEASE_STATUS.OVERDUE
    ));
    const hasAnyLease = isEdit && leases.some(l => l.assetId === existing.id);

    if (isEdit && hasActiveLease) {
      Toast.warning('Asset is currently attached to an active lease and cannot be modified until the lease is closed.');
      return;
    }

    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <div class="form-group">
        <label class="form-label required">Asset Name</label>
        <input type="text" name="name" class="form-input" value="${existing ? existing.name : ''}" required />
      </div>
      <div class="form-group">
        <label class="form-label required">Type</label>
        <select name="type" class="form-select">
          ${CONFIG.ASSET_TYPES.map(t => `<option value="${t}" ${existing && existing.type === t ? 'selected' : ''}>${t}</option>`).join('')}
        </select>
      </div>
      <div class="form-group">
        <label class="form-label required">Serial Number</label>
        <input type="text" name="serialNumber" class="form-input" value="${existing ? existing.serialNumber : ''}" ${hasAnyLease ? 'readonly title="Serial locked because leases reference this asset"' : ''} required />
      </div>
      <div class="form-group">
        <label class="form-label required">Acquisition Date</label>
        <input type="date" name="acquisitionDate" class="form-input" max="${getTodayDateString()}" value="${existing ? existing.acquisitionDate : ''}" required />
        <small class="text-muted">Must be on or before today's date</small>
      </div>
      <div style="display: grid; grid-template-columns: 2fr 1fr; gap: 12px;">
        <div class="form-group">
          <label class="form-label">Default Base Lease Rate ($)</label>
          <input type="number" step="0.01" name="defaultRate" class="form-input" value="${existing && existing.defaultRate !== undefined ? existing.defaultRate : ''}" placeholder="e.g. 45000" />
          <small class="text-muted">Auto-initializes base charges on new leases</small>
        </div>
        <div class="form-group">
          <label class="form-label">Frequency</label>
          <select name="defaultFrequency" class="form-select">
            <option value="Monthly" ${existing && existing.defaultFrequency === 'Daily' ? '' : 'selected'}>Monthly</option>
            <option value="Daily" ${existing && existing.defaultFrequency === 'Daily' ? 'selected' : ''}>Daily</option>
          </select>
        </div>
      </div>
      <div class="form-group">
        <label class="form-label required">Status</label>
        <select name="status" class="form-select" ${hasActiveLease ? 'disabled title="Status is system-managed (Leased) while an active lease is in progress"' : ''}>
          ${Object.values(CONFIG.ASSET_STATUS).map(s => `<option value="${s}" ${existing && existing.status === s ? 'selected' : ''}>${s}</option>`).join('')}
        </select>
      </div>
    `;

    Modal.showForm({
      title: isEdit ? 'Edit Asset Record' : 'Register New Asset',
      contentNode: formNode,
      submitText: isEdit ? 'Save Changes' : 'Register Asset',
      onSubmit: async () => {
        const name = formNode.querySelector('[name="name"]').value.trim();
        const type = formNode.querySelector('[name="type"]').value;
        const serialNumber = formNode.querySelector('[name="serialNumber"]').value.trim();
        const acquisitionDate = formNode.querySelector('[name="acquisitionDate"]').value;
        const defaultRateVal = formNode.querySelector('[name="defaultRate"]').value.trim();
        const defaultRate = defaultRateVal ? parseFloat(defaultRateVal) : 0;
        const defaultFrequency = formNode.querySelector('[name="defaultFrequency"]').value;
        const status = hasActiveLease ? existing.status : formNode.querySelector('[name="status"]').value;

        const valRules = {
          name: [
            { required: true, message: 'Asset name is required.' },
            { organizationName: true, message: 'Asset name must contain alphabetic characters and cannot be purely numeric.' },
            { maxLength: 100 }
          ],
          serialNumber: [
            { required: true, message: 'Serial number is required' },
            {
              custom: (val) => {
                const assets = Store.list('assets');
                const dup = assets.find(a => a.serialNumber.toLowerCase() === val.toLowerCase() && (!isEdit || a.id !== existing.id));
                return dup ? 'Serial number must be unique across the fleet.' : true;
              }
            }
          ],
          acquisitionDate: [
            { required: true, message: 'Acquisition date is required' },
            { dateNotFuture: true }
          ]
        };

        if (defaultRateVal) {
          valRules.defaultRate = [
            { number: true, message: 'Must be a valid number' },
            { positive: true, message: 'Rate must be greater than 0' },
            { maxDecimals: 2, message: 'At most 2 decimal places' }
          ];
        }

        const valResult = Validator.validate({ name, serialNumber, acquisitionDate, defaultRate: defaultRateVal }, valRules);

        if (!valResult.isValid) {
          displayFormErrors(formNode, valResult.errors);
          return false;
        }

        if (isEdit) {
          Store.update('assets', existing.id, { name, type, serialNumber, acquisitionDate, defaultRate, defaultFrequency, status }, 'Updated asset details');
          Toast.success(`Asset ${name} updated.`);
        } else {
          Store.create('assets', {
            name,
            type,
            serialNumber,
            acquisitionDate,
            defaultRate,
            defaultFrequency,
            status: CONFIG.ASSET_STATUS.AVAILABLE
          }, 'AST', 'Registered new asset');
          Toast.success(`Asset ${name} registered.`);
        }

        applyFilters();
        return true;
      }
    });
  }

  applyFilters();
}
