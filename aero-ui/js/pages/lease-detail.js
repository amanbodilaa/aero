import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { LeaseService } from '../services/lease-service.js';
import { formatDateDisplay, formatCurrency, getTodayDateString } from '../core/clock.js';
import { createBadge } from '../ui/badge.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { exportToCSV } from '../ui/export.js';
import { logAudit } from '../core/audit.js';

export function init(root, { params, user, router }) {
  const container = root.querySelector('#lease-detail-container');
  const leaseId = params.get('id');

  if (!leaseId) {
    router.navigate('/leases');
    return;
  }

  const lease = Store.get('leases', leaseId);
  if (!lease) {
    container.innerHTML = '<div class="card p-4"><h3>Lease Not Found</h3><a href="#/leases" class="btn btn-primary mt-2">Back to Leases</a></div>';
    return;
  }

  const customer = Store.get('customers', lease.customerId);
  const asset = Store.get('assets', lease.assetId);
  const duration = LeaseService.calculateDuration(lease.startDate, lease.endDate);
  const isOps = canEdit('leases', user.role);

  container.innerHTML = `
    <div class="page-header">
      <div>
        <div style="display: flex; align-items: center; gap: 12px;">
          <h1 class="page-header-title">Lease Contract ${lease.id}</h1>
          <span id="detail-status-badge"></span>
        </div>
        <p class="page-header-subtitle">Customer: ${customer ? customer.name : lease.customerId} &bull; Asset: ${asset ? asset.name : lease.assetId}</p>
      </div>
      <div class="page-header-actions">
        <a href="#/leases" class="btn btn-secondary">&larr; Back to Leases</a>
        ${isOps && lease.status === CONFIG.LEASE_STATUS.DRAFT ? `
          <button id="amend-lease-btn" class="btn btn-outline">Edit Proposal</button>
          <button id="delete-lease-btn" class="btn btn-danger">Delete Draft</button>
        ` : isOps && lease.status !== CONFIG.LEASE_STATUS.CLOSED ? `
          <button class="btn btn-outline" disabled title="Active leases cannot be deleted. Equipment must be returned and the lease formally closed.">🔒 Cannot Delete (Active)</button>
          <button id="amend-lease-btn" class="btn btn-outline">Amend Dates</button>
          <button id="close-lease-btn" class="btn btn-danger">Close Lease</button>
        ` : isOps && lease.status === CONFIG.LEASE_STATUS.CLOSED ? `
          <button id="delete-lease-btn" class="btn btn-outline-danger">Delete Closed Record</button>
        ` : ''}
      </div>
    </div>

    <!-- Navigation Tabs -->
    <div class="tabs-nav">
      <button class="tab-link active" data-tab="tab-summary">Contract Summary</button>
      <button class="tab-link" data-tab="tab-docs">Documents & Amendments</button>
      <button class="tab-link" data-tab="tab-billing">Charges & Financials</button>
      <button class="tab-link" data-tab="tab-history">Audit History</button>
    </div>

    <!-- Tab 1: Summary -->
    <div id="tab-summary" class="tab-pane active">
      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 20px;">
        <div class="card">
          <div class="card-header"><h3 class="card-title">Agreement Parameters</h3></div>
          <div class="card-body">
            <table class="data-table">
              <tr><th>Customer Name</th><td>${customer ? customer.name : '-'}</td></tr>
              <tr><th>Customer Contact</th><td>${customer ? `${customer.contactPerson} (${customer.email})` : '-'}</td></tr>
              <tr><th>Start Date</th><td>${formatDateDisplay(lease.startDate)}</td></tr>
              <tr><th>End Date</th><td>${formatDateDisplay(lease.endDate)}</td></tr>
              <tr><th>Agreed Duration</th><td><strong>${duration ? duration.text : '-'}</strong></td></tr>
              <tr><th>Return Status</th><td>${lease.actualReturnDate ? `Returned on ${formatDateDisplay(lease.actualReturnDate)} (${lease.returnCondition || 'Normal'})` : 'In service'}</td></tr>
            </table>
          </div>
        </div>

        <div class="card">
          <div class="card-header"><h3 class="card-title">Contracted Equipment</h3></div>
          <div class="card-body">
            <table class="data-table">
              <tr><th>Asset Name</th><td>${asset ? asset.name : '-'}</td></tr>
              <tr><th>Equipment Type</th><td>${asset ? asset.type : '-'}</td></tr>
              <tr><th>Serial Number</th><td><code>${asset ? asset.serialNumber : '-'}</code></td></tr>
              <tr><th>Asset Status</th><td><span id="asset-badge-slot"></span></td></tr>
              <tr><th>Acquisition Date</th><td>${asset ? formatDateDisplay(asset.acquisitionDate) : '-'}</td></tr>
            </table>
          </div>
        </div>
      </div>
    </div>

    <!-- Tab 2: Documents -->
    <div id="tab-docs" class="tab-pane">
      <div class="card">
        <div class="card-header">
          <h3 class="card-title">Attached Legal Contracts & Agreements</h3>
          ${isOps ? `<button id="upload-doc-btn" class="btn btn-sm btn-primary">+ Upload Document</button>` : ''}
        </div>
        <div class="card-body" id="docs-list-slot"></div>
      </div>
    </div>

    <!-- Tab 3: Billing -->
    <div id="tab-billing" class="tab-pane">
      <div class="card mb-4" style="margin-bottom: 20px;">
        <div class="card-header"><h3 class="card-title">Active Lease Charges</h3></div>
        <div class="card-body" id="charges-slot"></div>
      </div>
      <div class="card">
        <div class="card-header"><h3 class="card-title">Billing & Invoice Records</h3></div>
        <div class="card-body" id="billing-slot"></div>
      </div>
    </div>

    <!-- Tab 4: History -->
    <div id="tab-history" class="tab-pane">
      <div class="card">
        <div class="card-header"><h3 class="card-title">Lifecycle & Governance Log</h3></div>
        <div class="card-body" id="history-slot"></div>
      </div>
    </div>
  `;

  // Attach status badges
  root.querySelector('#detail-status-badge').appendChild(createBadge(lease.status));
  if (asset) root.querySelector('#asset-badge-slot').appendChild(createBadge(asset.status));

  // Tabs switching
  root.querySelectorAll('.tab-link').forEach(btn => {
    btn.addEventListener('click', () => {
      root.querySelectorAll('.tab-link').forEach(b => b.classList.remove('active'));
      root.querySelectorAll('.tab-pane').forEach(p => p.classList.remove('active'));
      btn.classList.add('active');
      root.querySelector('#' + btn.dataset.tab).classList.add('active');
    });
  });

  // Amend button
  const amendBtn = root.querySelector('#amend-lease-btn');
  if (amendBtn) amendBtn.addEventListener('click', () => router.navigate(`/lease-form?id=${lease.id}`));

  // Delete button (Draft or Closed)
  const deleteBtn = root.querySelector('#delete-lease-btn');
  if (deleteBtn) {
    deleteBtn.addEventListener('click', async () => {
      const isDraft = lease.status === CONFIG.LEASE_STATUS.DRAFT;
      const confirmed = await Modal.confirm({
        title: `Delete Lease ${lease.id}`,
        message: `Are you sure you want to permanently delete ${isDraft ? 'draft' : 'closed'} lease record ${lease.id}?`,
        confirmText: 'Delete Lease',
        confirmClass: 'btn-danger'
      });
      if (confirmed) {
        Store.list('charges').filter(c => c.leaseId === lease.id).forEach(c => {
          Store.delete('charges', c.id, `Cleaned up from deleted lease ${lease.id}`);
        });
        Store.delete('leases', lease.id, `Deleted ${isDraft ? 'draft' : 'closed'} lease`);
        Toast.success(`Lease ${lease.id} deleted.`);
        router.navigate('/leases');
      }
    });
  }

  // Close button (US-19)
  const closeBtn = root.querySelector('#close-lease-btn');
  if (closeBtn) {
    closeBtn.addEventListener('click', async () => {
      const check = LeaseService.canCloseLease(lease.id);
      if (!check.canClose) {
        await Modal.confirm({
          title: 'Cannot Close Lease',
          message: check.reason,
          confirmText: 'Acknowledge',
          confirmClass: 'btn-secondary'
        });
        return;
      }

      const formNode = document.createElement('div');
      formNode.innerHTML = `
        <div class="form-group">
          <label class="form-label required">Actual Asset Return Date</label>
          <input type="date" name="actualReturnDate" class="form-input" min="${lease.startDate}" max="${getTodayDateString()}" value="${getTodayDateString()}" required />
          <small class="text-muted">Must be between lease start date (${formatDateDisplay(lease.startDate)}) and today</small>
        </div>
        <div class="form-group">
          <label class="form-label required">Return Inspection Condition</label>
          <select name="returnCondition" class="form-select">
            ${CONFIG.RETURN_CONDITIONS.map(c => `<option value="${c}">${c}</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label class="form-label required">Closure Remarks / Sign-off</label>
          <textarea name="remarks" class="form-textarea" rows="2" placeholder="Record return audit details" required></textarea>
        </div>
      `;

      Modal.showForm({
        title: `Close Lease ${lease.id}`,
        contentNode: formNode,
        submitText: 'Formalize Closure',
        onSubmit: async () => {
          const actualReturnDate = formNode.querySelector('[name="actualReturnDate"]').value;
          const returnCondition = formNode.querySelector('[name="returnCondition"]').value;
          const remarks = formNode.querySelector('[name="remarks"]').value.trim();

          if (!actualReturnDate) {
            Toast.error('Please enter the actual return date.');
            return false;
          }
          if (actualReturnDate < lease.startDate) {
            Toast.error('Actual return date cannot precede the lease start date.');
            return false;
          }

          LeaseService.closeLease(lease.id, actualReturnDate, returnCondition, remarks);
          Toast.success(`Lease ${lease.id} closed and asset returned to fleet.`);
          router.navigate(`/lease-detail?id=${lease.id}`);
          return true;
        }
      });
    });
  }

  // Document Upload (US-14, US-15)
  const uploadBtn = root.querySelector('#upload-doc-btn');
  if (uploadBtn) {
    uploadBtn.addEventListener('click', () => {
      const formNode = document.createElement('div');
      formNode.innerHTML = `
        <div class="form-group">
          <label class="form-label required">Document Type</label>
          <select name="docType" class="form-select">
            ${CONFIG.DOCUMENT_TYPES.map(t => `<option value="${t}">${t}</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label class="form-label required">Select File</label>
          <input type="file" name="file" class="form-input" accept=".pdf,.docx,.jpg,.png" required />
          <small class="text-muted">Allowed types: PDF, DOCX, JPG, PNG (Max 10MB)</small>
        </div>
      `;

      Modal.showForm({
        title: `Upload Document for Lease ${lease.id}`,
        contentNode: formNode,
        submitText: 'Upload Document',
        onSubmit: async () => {
          const docType = formNode.querySelector('[name="docType"]').value;
          const fileInput = formNode.querySelector('[name="file"]');
          if (!fileInput.files || fileInput.files.length === 0) {
            Toast.error('Please choose a file to upload.');
            return false;
          }

          const file = fileInput.files[0];
          if (file.size > CONFIG.MAX_DOC_SIZE_BYTES) {
            Toast.error('File size exceeds the 10MB maximum limit.');
            return false;
          }

          // Versioning if file with same name exists
          const existingDocs = Store.list('documents').filter(d => d.leaseId === lease.id && d.fileName === file.name);
          const nextVersion = existingDocs.length > 0 ? Math.max(...existingDocs.map(d => d.version)) + 1 : 1;

          Store.create('documents', {
            leaseId: lease.id,
            fileName: file.name,
            docType,
            version: nextVersion,
            sizeBytes: file.size,
            mimeType: file.type || 'application/octet-stream',
            uploadedBy: user.id,
            uploadedAt: new Date().toISOString()
          }, 'DOC', `Uploaded document ${file.name} (v${nextVersion})`);

          Toast.success(`Document "${file.name}" (v${nextVersion}) uploaded successfully.`);
          renderDocuments();
          return true;
        }
      });
    });
  }

  function renderDocuments() {
    const slot = root.querySelector('#docs-list-slot');
    const docs = Store.list('documents').filter(d => d.leaseId === lease.id);
    if (docs.length === 0) {
      slot.innerHTML = '<div class="empty-state"><div class="empty-state-title">No documents uploaded yet</div></div>';
      return;
    }

    slot.innerHTML = `
      <table class="data-table">
        <thead>
          <tr>
            <th>Document Name</th>
            <th>Type</th>
            <th>Version</th>
            <th>Size</th>
            <th>Uploaded At</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          ${docs.map(d => `
            <tr>
              <td>📄 <strong>${d.fileName}</strong></td>
              <td>${d.docType}</td>
              <td><span class="badge badge-info">v${d.version}</span></td>
              <td>${(d.sizeBytes / (1024 * 1024)).toFixed(2)} MB</td>
              <td>${formatDateDisplay(d.uploadedAt.split('T')[0])}</td>
              <td>
                <button class="btn btn-sm btn-outline download-doc-btn" data-id="${d.id}" data-name="${d.fileName}">Download</button>
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;

    slot.querySelectorAll('.download-doc-btn').forEach(b => {
      b.addEventListener('click', () => {
        logAudit({
          action: 'DOWNLOAD',
          entityType: 'documents',
          entityId: b.dataset.id,
          reason: `Downloaded file ${b.dataset.name}`
        });
        Toast.success(`Downloading ${b.dataset.name}...`);
      });
    });
  }

  function renderChargesAndBilling() {
    const chargesSlot = root.querySelector('#charges-slot');
    const billingSlot = root.querySelector('#billing-slot');

    const charges = Store.list('charges').filter(c => c.leaseId === lease.id);
    const billings = Store.list('billing').filter(b => b.leaseId === lease.id);

    if (charges.length === 0) {
      chargesSlot.innerHTML = '<p class="text-muted">No charges configured for this lease.</p>';
    } else {
      chargesSlot.innerHTML = `
        <table class="data-table">
          <thead>
            <tr><th>Charge Type</th><th>Rate</th><th>Frequency</th><th>Effective Date</th></tr>
          </thead>
          <tbody>
            ${charges.map(c => `
              <tr>
                <td>${c.chargeType}</td>
                <td><strong>${formatCurrency(c.rate, c.currency)}</strong></td>
                <td>${c.frequency}</td>
                <td>${formatDateDisplay(c.effectiveDate)}</td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      `;
    }

    if (billings.length === 0) {
      billingSlot.innerHTML = '<p class="text-muted">No billing records generated for this lease yet.</p>';
    } else {
      billingSlot.innerHTML = `
        <table class="data-table">
          <thead>
            <tr><th>Billing ID</th><th>Period</th><th>Billed Amount</th><th>Expected</th><th>Variance</th><th>Status</th></tr>
          </thead>
          <tbody>
            ${billings.map(b => `
              <tr>
                <td><strong>${b.id}</strong></td>
                <td>${formatDateDisplay(b.periodStart)} &rarr; ${formatDateDisplay(b.periodEnd)}</td>
                <td>${formatCurrency(b.amount)}</td>
                <td>${formatCurrency(b.expectedAmount)}</td>
                <td style="color: ${b.variance > 0 ? 'var(--color-danger)' : 'inherit'}; font-weight: ${b.variance !== 0 ? '700' : 'normal'}">${formatCurrency(b.variance)}</td>
                <td><span class="billing-badge-slot" data-status="${b.status}"></span></td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      `;

      billingSlot.querySelectorAll('.billing-badge-slot').forEach(el => {
        el.appendChild(createBadge(el.dataset.status));
      });
    }
  }

  function renderHistory() {
    const slot = root.querySelector('#history-slot');
    const audits = Store.list('audits').filter(a => a.entityId === lease.id);

    if (audits.length === 0) {
      slot.innerHTML = '<p class="text-muted">No audit events recorded for this lease.</p>';
      return;
    }

    slot.innerHTML = `
      <table class="data-table">
        <thead>
          <tr><th>Timestamp</th><th>User</th><th>Role</th><th>Action</th><th>Notes / Reason</th></tr>
        </thead>
        <tbody>
          ${audits.map(a => `
            <tr>
              <td>${formatDateDisplay(a.displayDate)} ${a.timestamp.split('T')[1].substring(0, 5)}</td>
              <td>${a.userName}</td>
              <td>${a.role}</td>
              <td><strong>${a.action}</strong></td>
              <td>${a.reason}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;
  }

  renderDocuments();
  renderChargesAndBilling();
  renderHistory();
}
