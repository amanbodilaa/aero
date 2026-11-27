import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { BillingService } from '../services/billing-service.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { formatDateDisplay, formatCurrency, getTodayDateString } from '../core/clock.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors } from '../ui/form.js';

export function init(root, { user, router }) {
  const container = root.querySelector('#billing-view-container');
  container.innerHTML = '';

  const editable = canEdit('billing', user.role);

  const header = createPageHeader({
    title: 'Billing & Invoice Registry',
    subtitle: 'Periodic lease invoices, contractual calculations, variance audits & corrections (US-24, US-25, US-26)',
    actions: editable ? [
      {
        label: '+ New Billing Record',
        class: 'btn-primary',
        onClick: () => openBillingModal()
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
          ...Object.values(CONFIG.BILLING_STATUS).map(s => ({ value: s, label: s }))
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
      label: 'Billed Amount',
      sortable: true,
      render: (val) => `<strong>${formatCurrency(val)}</strong>`
    },
    {
      key: 'expectedAmount',
      label: 'Calculated Expected',
      sortable: true,
      render: (val) => formatCurrency(val)
    },
    {
      key: 'variance',
      label: 'Variance',
      sortable: true,
      render: (val) => {
        const v = Number(val) || 0;
        const color = v > 0 ? 'var(--color-danger)' : v < 0 ? 'var(--color-info)' : 'inherit';
        return `<span style="color: ${color}; font-weight: ${v !== 0 ? '700' : 'normal'}">${formatCurrency(v)}</span>`;
      }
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
      label: 'Status Transitions & Actions',
      render: (_, row) => {
        const div = document.createElement('div');
        div.style.display = 'flex';
        div.style.gap = '6px';
        div.style.flexWrap = 'wrap';

        const nextStatuses = BillingService.getValidNextStatuses(row.status);

        nextStatuses.forEach(st => {
          const btn = document.createElement('button');
          btn.className = `btn btn-sm ${st === CONFIG.BILLING_STATUS.CANCELLED ? 'btn-outline-danger' : 'btn-outline'}`;
          btn.textContent = st;
          btn.addEventListener('click', async () => {
            if (st === CONFIG.BILLING_STATUS.CANCELLED) {
              const reason = prompt('Please enter a cancellation reason:');
              if (!reason) return;
              Store.update('billing', row.id, { status: st, cancellationReason: reason }, `Cancelled billing record: ${reason}`);
              Toast.warning(`Billing ${row.id} cancelled.`);
            } else {
              Store.update('billing', row.id, { status: st }, `Progressed status to ${st}`);
              Toast.success(`Billing ${row.id} moved to ${st}.`);
            }
            applyFilters();
          });
          div.appendChild(btn);
        });

        // Correction button (US-26)
        if (row.status !== CONFIG.BILLING_STATUS.CLOSED && row.status !== CONFIG.BILLING_STATUS.CANCELLED) {
          const corrBtn = document.createElement('button');
          corrBtn.className = 'btn btn-sm btn-ghost';
          corrBtn.textContent = '✏️ Correct';
          corrBtn.addEventListener('click', () => openCorrectionModal(row));
          div.appendChild(corrBtn);
        }

        return div;
      }
    });
  }

  let table = null;

  function applyFilters() {
    let list = Store.list('billing');
    if (searchTerm) {
      list = list.filter(b => b.id.toLowerCase().includes(searchTerm) || b.leaseId.toLowerCase().includes(searchTerm));
    }
    if (statusFilter) {
      list = list.filter(b => b.status === statusFilter);
    }

    if (!table) {
      table = createDataTable({ columns, data: list });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  function openBillingModal() {
    const eligibleLeases = Store.list('leases').filter(l => l.status !== CONFIG.LEASE_STATUS.DRAFT);
    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <div class="form-group">
        <label class="form-label required">Lease Contract</label>
        <select name="leaseId" class="form-select" required>
          <option value="">Select eligible lease...</option>
          ${eligibleLeases.map(l => `<option value="${l.id}">${l.id} (${l.startDate} to ${l.endDate}) - ${l.status}</option>`).join('')}
        </select>
      </div>

      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 12px;">
        <div class="form-group">
          <label class="form-label required">Period Start</label>
          <input type="date" name="periodStart" class="form-input" required />
        </div>
        <div class="form-group">
          <label class="form-label required">Period End</label>
          <input type="date" name="periodEnd" class="form-input" required />
        </div>
      </div>

      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 12px;">
        <div class="form-group">
          <label class="form-label required">Invoice Amount ($)</label>
          <input type="number" step="0.01" name="amount" class="form-input" required />
        </div>
        <div class="form-group">
          <label class="form-label required">Billing Date</label>
          <input type="date" name="billingDate" class="form-input" max="${getTodayDateString()}" value="${getTodayDateString()}" required />
          <small class="text-muted">Invoice issue date (today or earlier)</small>
        </div>
      </div>

      <div class="card p-3 mb-3" style="background: #F8FAFC; border: 1px dashed var(--color-border); padding: 12px; margin-bottom: 12px;">
        <div style="display: flex; justify-content: space-between; font-size: 13px;">
          <span>Contractual Expected: <strong id="calc-expected">$0.00</strong></span>
          <span>Calculated Variance: <strong id="calc-variance">$0.00</strong></span>
        </div>
      </div>
    `;

    const leaseSel = formNode.querySelector('[name="leaseId"]');
    const startIn = formNode.querySelector('[name="periodStart"]');
    const endIn = formNode.querySelector('[name="periodEnd"]');
    const amtIn = formNode.querySelector('[name="amount"]');
    const expDisplay = formNode.querySelector('#calc-expected');
    const varDisplay = formNode.querySelector('#calc-variance');

    function recalc() {
      const lid = leaseSel.value;
      const s = startIn.value;
      const e = endIn.value;
      const a = parseFloat(amtIn.value) || 0;

      const targetLease = Store.get('leases', lid);
      if (targetLease) {
        startIn.min = targetLease.startDate;
        startIn.max = targetLease.endDate;
        endIn.min = s ? s : targetLease.startDate;
        endIn.max = targetLease.endDate;
      }
      if (s) endIn.min = s;
      if (e) startIn.max = e;

      if (lid && s && e) {
        const exp = BillingService.calculateExpectedAmount(lid, s, e);
        const diff = BillingService.calculateVariance(a, exp);
        expDisplay.textContent = formatCurrency(exp);
        varDisplay.textContent = formatCurrency(diff);
      }
    }

    leaseSel.addEventListener('change', recalc);
    startIn.addEventListener('change', recalc);
    endIn.addEventListener('change', recalc);
    amtIn.addEventListener('input', recalc);

    Modal.showForm({
      title: 'Generate Billing Record',
      contentNode: formNode,
      submitText: 'Create Draft Invoice',
      onSubmit: async () => {
        const leaseId = leaseSel.value;
        const periodStart = startIn.value;
        const periodEnd = endIn.value;
        const amount = parseFloat(amtIn.value);
        const billingDate = formNode.querySelector('[name="billingDate"]').value;

        const valResult = Validator.validate({ leaseId, periodStart, periodEnd, amount, billingDate }, {
          leaseId: [{ required: true, message: 'Please select a lease.' }],
          periodStart: [{ required: true, message: 'Period start is required.' }],
          periodEnd: [
            { required: true, message: 'Period end is required.' },
            {
              custom: (val, d) => {
                if (d.periodStart && val < d.periodStart) return 'Period end cannot be before period start.';
                const l = Store.get('leases', d.leaseId);
                if (l && (d.periodStart < l.startDate || val > l.endDate)) {
                  return `Billing period must sit within lease term (${l.startDate} to ${l.endDate}).`;
                }
                return true;
              }
            }
          ],
          amount: [
            { required: true, message: 'Amount is required.' },
            { positive: true, message: 'Must be greater than 0.' }
          ],
          billingDate: [{ required: true, message: 'Billing date is required.' }]
        });

        if (!valResult.isValid) {
          displayFormErrors(formNode, valResult.errors);
          return false;
        }

        // Check duplicate billing overlap
        const dupCheck = BillingService.checkDuplicateBilling(leaseId, periodStart, periodEnd);
        if (dupCheck.duplicate) {
          displayFormErrors(formNode, {
            periodStart: `Overlaps with existing non-cancelled billing record ${dupCheck.conflictingRecord.id} (${dupCheck.conflictingRecord.periodStart} to ${dupCheck.conflictingRecord.periodEnd}).`
          });
          return false;
        }

        const expectedAmount = BillingService.calculateExpectedAmount(leaseId, periodStart, periodEnd);
        const variance = BillingService.calculateVariance(amount, expectedAmount);

        Store.create('billing', {
          leaseId,
          periodStart,
          periodEnd,
          amount,
          billingDate,
          status: CONFIG.BILLING_STATUS.DRAFT,
          expectedAmount,
          variance,
          cancellationReason: null
        }, 'BIL', 'Generated billing draft');

        Toast.success('Billing record drafted.');
        applyFilters();
        return true;
      }
    });
  }

  function openCorrectionModal(record) {
    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <p style="font-size: 13px; margin-bottom: 12px;"><strong>Original Record:</strong> ${record.id} (${record.leaseId}) | Current Billed: ${formatCurrency(record.amount)}</p>
      
      <div class="form-group">
        <label class="form-label required">Adjusted Billed Amount ($)</label>
        <input type="number" step="0.01" name="amount" class="form-input" value="${record.amount}" required />
      </div>

      <div class="form-group">
        <label class="form-label required">Mandatory Audit Justification / Reason</label>
        <textarea name="reason" class="form-textarea" rows="2" placeholder="Explain why this invoice is being adjusted" required></textarea>
      </div>

      <div class="card p-3 mb-2" style="background: #F8FAFC; border: 1px dashed var(--color-border); padding: 10px;">
        <div style="font-size: 13px;">
          <div>Contractual Expected: <strong>${formatCurrency(record.expectedAmount)}</strong></div>
          <div>New Calculated Variance: <strong id="new-corr-var">${formatCurrency(record.variance)}</strong></div>
        </div>
      </div>
    `;

    const amtIn = formNode.querySelector('[name="amount"]');
    const varEl = formNode.querySelector('#new-corr-var');

    amtIn.addEventListener('input', () => {
      const a = parseFloat(amtIn.value) || 0;
      const v = BillingService.calculateVariance(a, record.expectedAmount);
      varEl.textContent = formatCurrency(v);
    });

    Modal.showForm({
      title: `Formal Correction for Invoice ${record.id}`,
      contentNode: formNode,
      submitText: 'Apply Correction & Audit',
      onSubmit: async () => {
        const newAmt = parseFloat(amtIn.value);
        const reason = formNode.querySelector('[name="reason"]').value.trim();

        if (isNaN(newAmt) || newAmt <= 0) {
          Toast.error('Please enter a valid positive amount.');
          return false;
        }
        if (!reason) {
          Toast.error('Correction reason is mandatory for governance compliance.');
          return false;
        }

        const oldValues = { amount: record.amount, variance: record.variance };
        const newVariance = BillingService.calculateVariance(newAmt, record.expectedAmount);
        const newValues = { amount: newAmt, variance: newVariance };

        Store.create('billing_corrections', {
          billingId: record.id,
          date: new Date().toISOString(),
          userId: user.id,
          reason,
          oldValues,
          newValues
        }, 'COR', `Billing correction: ${reason}`);

        Store.update('billing', record.id, {
          amount: newAmt,
          variance: newVariance
        }, `Corrected invoice amount: ${reason}`);

        Toast.success(`Invoice ${record.id} corrected with audit trace.`);
        applyFilters();
        return true;
      }
    });
  }

  applyFilters();
}
