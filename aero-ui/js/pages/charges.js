import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { createPageHeader } from '../ui/layout.js';
import { createDataTable } from '../ui/table.js';
import { formatDateDisplay, formatCurrency, getTodayDateString } from '../core/clock.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors } from '../ui/form.js';

export function init(root, { user }) {
  const container = root.querySelector('#charges-view-container');
  container.innerHTML = '';

  const editable = canEdit('charges', user.role);

  const header = createPageHeader({
    title: 'Lease Rate Schedules & Charges',
    subtitle: 'Daily & monthly billing rate definitions for contracted fleet assets (US-22, US-23)',
    actions: editable ? [
      {
        label: '+ Add Charge Rate',
        class: 'btn-primary',
        onClick: () => openChargeModal()
      }
    ] : []
  });
  container.appendChild(header);

  const columns = [
    { key: 'id', label: 'Charge ID', sortable: true },
    {
      key: 'leaseId',
      label: 'Lease Contract',
      sortable: true,
      render: (val) => {
        const l = Store.get('leases', val);
        const a = l ? Store.get('assets', l.assetId) : null;
        return `<strong>${val}</strong> ${a ? `(${a.name})` : ''}`;
      }
    },
    { key: 'chargeType', label: 'Rate Category', sortable: true },
    {
      key: 'rate',
      label: 'Agreed Rate',
      sortable: true,
      render: (val, row) => `<strong>${formatCurrency(val, row.currency)}</strong>`
    },
    {
      key: 'frequency',
      label: 'Frequency',
      sortable: true,
      render: (val) => `<span class="badge ${val === 'Monthly' ? 'badge-info' : 'badge-active'}">${val}</span>`
    },
    {
      key: 'effectiveDate',
      label: 'Effective Date',
      sortable: true,
      render: (val) => formatDateDisplay(val)
    }
  ];

  if (editable) {
    columns.push({
      key: 'actions',
      label: 'Actions',
      render: (_, row) => {
        const lease = Store.get('leases', row.leaseId);
        const isClosed = lease && lease.status === CONFIG.LEASE_STATUS.CLOSED;
        const billings = Store.list('billing').filter(b => b.leaseId === row.leaseId && b.status !== CONFIG.BILLING_STATUS.CANCELLED);
        const hasBilling = billings.length > 0;

        if (isClosed) {
          const span = document.createElement('span');
          span.className = 'badge badge-muted';
          span.textContent = 'Locked (Closed)';
          span.title = 'Charges cannot be modified on a closed lease';
          return span;
        }

        if (hasBilling) {
          const span = document.createElement('span');
          span.className = 'badge badge-muted';
          span.textContent = 'Locked (Billed)';
          span.title = `Charge rate is locked because ${billings.length} billing record(s) exist for this lease`;
          return span;
        }

        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline';
        editBtn.textContent = 'Edit Rate';
        editBtn.addEventListener('click', () => openChargeModal(row));
        return editBtn;
      }
    });
  }

  let table = null;

  function refreshTable() {
    const data = Store.list('charges');
    if (!table) {
      table = createDataTable({ columns, data });
      container.appendChild(table.element);
    } else {
      table.updateData(data);
    }
  }

  function openChargeModal(existing = null) {
    const isEdit = !!existing;

    if (isEdit) {
      const targetLease = Store.get('leases', existing.leaseId);
      if (targetLease && targetLease.status === CONFIG.LEASE_STATUS.CLOSED) {
        Toast.warning('Charges cannot be modified on a closed lease.');
        return;
      }
      const billings = Store.list('billing').filter(b => b.leaseId === existing.leaseId && b.status !== CONFIG.BILLING_STATUS.CANCELLED);
      if (billings.length > 0) {
        Toast.warning('Charge rates cannot be modified once billing records exist for this lease.');
        return;
      }
    }

    const leases = Store.list('leases').filter(l => l.status !== CONFIG.LEASE_STATUS.CLOSED);

    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <div class="form-group">
        <label class="form-label required">Target Lease Contract</label>
        <select name="leaseId" class="form-select" ${isEdit ? 'disabled' : ''}>
          ${leases.map(l => `<option value="${l.id}" ${existing && existing.leaseId === l.id ? 'selected' : ''}>${l.id} (${l.startDate} to ${l.endDate})</option>`).join('')}
        </select>
      </div>

      <div class="form-group">
        <label class="form-label required">Rate Category</label>
        <select name="chargeType" class="form-select">
          ${CONFIG.CHARGE_TYPES.map(t => `<option value="${t}" ${existing && existing.chargeType === t ? 'selected' : ''}>${t}</option>`).join('')}
        </select>
      </div>

      <div style="display: grid; grid-template-columns: 2fr 1fr; gap: 12px;">
        <div class="form-group">
          <label class="form-label required">Rate Amount ($)</label>
          <input type="number" step="0.01" name="rate" class="form-input" value="${existing ? existing.rate : ''}" required />
        </div>

        <div class="form-group">
          <label class="form-label required">Frequency</label>
          <select name="frequency" class="form-select">
            ${CONFIG.CHARGE_FREQUENCIES.map(f => `<option value="${f}" ${existing && existing.frequency === f ? 'selected' : ''}>${f}</option>`).join('')}
          </select>
        </div>
      </div>

      <div class="form-group">
        <label class="form-label required">Effective Date</label>
        <input type="date" name="effectiveDate" class="form-input" value="${existing ? existing.effectiveDate : ''}" required />
        <small class="text-muted" id="eff-date-hint">Must sit within contract period</small>
      </div>
    `;

    const leaseSel = formNode.querySelector('[name="leaseId"]');
    const effInput = formNode.querySelector('[name="effectiveDate"]');
    const effHint = formNode.querySelector('#eff-date-hint');

    function updateEffBounds() {
      const lid = isEdit ? existing.leaseId : (leaseSel ? leaseSel.value : null);
      const targetLease = Store.get('leases', lid);
      if (targetLease) {
        const billings = Store.list('billing').filter(b => b.leaseId === lid && b.status !== CONFIG.BILLING_STATUS.CANCELLED);
        let minAllowedDate = targetLease.startDate;
        billings.forEach(b => {
          if (b.periodEnd && b.periodEnd > minAllowedDate) {
            minAllowedDate = b.periodEnd;
          }
        });
        effInput.min = minAllowedDate;
        effInput.max = targetLease.endDate;
        if (effHint) {
          if (billings.length > 0) {
            effHint.textContent = `Allowed window (after latest billing): ${formatDateDisplay(minAllowedDate)} to ${formatDateDisplay(targetLease.endDate)}`;
          } else {
            effHint.textContent = `Allowed window: ${formatDateDisplay(targetLease.startDate)} to ${formatDateDisplay(targetLease.endDate)}`;
          }
        }
      }
    }
    if (leaseSel) leaseSel.addEventListener('change', updateEffBounds);
    updateEffBounds();

    Modal.showForm({
      title: isEdit ? 'Edit Charge Rate' : 'Configure New Lease Charge',
      contentNode: formNode,
      submitText: isEdit ? 'Save Rate' : 'Create Charge',
      onSubmit: async () => {
        const leaseId = isEdit ? existing.leaseId : formNode.querySelector('[name="leaseId"]').value;
        const chargeType = formNode.querySelector('[name="chargeType"]').value;
        const rate = parseFloat(formNode.querySelector('[name="rate"]').value);
        const frequency = formNode.querySelector('[name="frequency"]').value;
        const effectiveDate = formNode.querySelector('[name="effectiveDate"]').value;

        const valResult = Validator.validate({ rate, effectiveDate }, {
          rate: [
            { required: true, message: 'Rate is required.' },
            { number: true, message: 'Must be a valid number.' },
            { positive: true, message: 'Rate must be strictly greater than 0.' },
            { maxDecimals: 2, message: 'At most 2 decimal places.' }
          ],
          effectiveDate: [
            { required: true, message: 'Effective date is required.' },
            {
              custom: (val) => {
                const targetLease = Store.get('leases', leaseId);
                if (targetLease && val < targetLease.startDate) {
                  return `Effective date cannot be earlier than lease start date (${targetLease.startDate}).`;
                }
                const billings = Store.list('billing').filter(b => b.leaseId === leaseId && b.status !== CONFIG.BILLING_STATUS.CANCELLED);
                for (const b of billings) {
                  if (b.periodEnd && val <= b.periodEnd) {
                    return `Effective date cannot be on or before already billed periods (latest billed up to ${formatDateDisplay(b.periodEnd)}).`;
                  }
                }
                return true;
              }
            }
          ]
        });

        if (!valResult.isValid) {
          displayFormErrors(formNode, valResult.errors);
          return false;
        }

        if (isEdit) {
          Store.update('charges', existing.id, { chargeType, rate, frequency, effectiveDate }, 'Amended charge rate');
          Toast.success('Charge rate updated.');
        } else {
          Store.create('charges', {
            leaseId,
            chargeType,
            rate,
            currency: 'USD',
            frequency,
            effectiveDate
          }, 'CHG', 'Configured new lease rate');
          Toast.success('Charge rate added.');
        }

        refreshTable();
        return true;
      }
    });
  }

  refreshTable();
}
