import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { LeaseService } from '../services/lease-service.js';
import { NotificationService } from '../services/notification-service.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors, clearFormErrors } from '../ui/form.js';
import { Toast } from '../ui/toast.js';

export function init(root, { params, user, router }) {
  const leaseId = params.get('id');
  const isEdit = !!leaseId;

  const form = root.querySelector('#lease-editor-form');
  const titleEl = root.querySelector('#lease-form-title');
  const customerSelect = root.querySelector('#lease-customer');
  const assetSelect = root.querySelector('#lease-asset');
  const startDateInput = root.querySelector('#lease-start-date');
  const endDateInput = root.querySelector('#lease-end-date');
  const durationInput = root.querySelector('#lease-duration-display');
  const reasonGroup = root.querySelector('#change-reason-group');
  const reasonInput = root.querySelector('#lease-change-reason');

  root.querySelector('#cancel-lease-btn').addEventListener('click', () => router.navigate('/leases'));
  root.querySelector('#form-back-btn').addEventListener('click', () => router.navigate('/leases'));

  let existingLease = null;
  let hasBilling = false;

  if (isEdit) {
    existingLease = Store.get('leases', leaseId);
    if (!existingLease) {
      Toast.error('Lease not found');
      router.navigate('/leases');
      return;
    }
    titleEl.textContent = `Amend Lease ${existingLease.id}`;
    reasonGroup.classList.remove('hidden');

    const billings = Store.list('billing').filter(b => b.leaseId === leaseId);
    hasBilling = billings.length > 0;
  }

  // Populate Customers (Only Active customers unless already selected)
  const customers = Store.list('customers').filter(c => c.status === CONFIG.CUSTOMER_STATUS.ACTIVE || (existingLease && existingLease.customerId === c.id));
  customerSelect.innerHTML = '<option value="">Select customer...</option>' +
    customers.map(c => `<option value="${c.id}" ${existingLease && existingLease.customerId === c.id ? 'selected' : ''}>${c.name} (${c.id})</option>`).join('');

  // Populate Assets (Only Available assets or currently assigned)
  const assets = Store.list('assets').filter(a => a.status === CONFIG.ASSET_STATUS.AVAILABLE || (existingLease && existingLease.assetId === a.id));
  assetSelect.innerHTML = '<option value="">Select asset...</option>' +
    assets.map(a => `<option value="${a.id}" ${existingLease && existingLease.assetId === a.id ? 'selected' : ''}>${a.name} [${a.serialNumber}] (${a.type})${a.defaultRate ? ` — $${a.defaultRate.toLocaleString()}/${a.defaultFrequency === 'Daily' ? 'day' : 'mo'}` : ''}</option>`).join('');

  if (hasBilling) {
    customerSelect.disabled = true;
    assetSelect.disabled = true;
    customerSelect.title = 'Customer is locked because billing records exist';
    assetSelect.title = 'Asset is locked because billing records exist';
  }

  if (existingLease) {
    startDateInput.value = existingLease.startDate;
    endDateInput.value = existingLease.endDate;
    endDateInput.min = existingLease.startDate;
    startDateInput.max = existingLease.endDate;
    updateDuration();
  }

  function updateDuration() {
    const s = startDateInput.value;
    const e = endDateInput.value;
    if (s) {
      endDateInput.min = s;
    }
    if (e) {
      startDateInput.max = e;
    }
    if (s && e) {
      const dur = LeaseService.calculateDuration(s, e);
      durationInput.value = dur ? dur.text : 'Invalid dates';
    } else {
      durationInput.value = '';
    }
  }

  startDateInput.addEventListener('input', updateDuration);
  startDateInput.addEventListener('change', updateDuration);
  endDateInput.addEventListener('input', updateDuration);
  endDateInput.addEventListener('change', updateDuration);

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    clearFormErrors(form);

    const customerId = existingLease && hasBilling ? existingLease.customerId : customerSelect.value;
    const assetId = existingLease && hasBilling ? existingLease.assetId : assetSelect.value;
    const startDate = startDateInput.value;
    const endDate = endDateInput.value;
    const reason = isEdit ? reasonInput.value.trim() : 'New lease creation';

    const valResult = Validator.validate({ customerId, assetId, startDate, endDate, reason }, {
      customerId: [{ required: true, message: 'Please select a customer.' }],
      assetId: [{ required: true, message: 'Please select an asset.' }],
      startDate: [{ required: true, message: 'Start date is required.' }],
      endDate: [
        { required: true, message: 'End date is required.' },
        {
          custom: (val, d) => {
            if (d.startDate && val <= d.startDate) {
              return 'End date must be strictly after the start date.';
            }
            return true;
          }
        }
      ],
      reason: isEdit ? [{ required: true, message: 'Reason for amendment is required.' }, { maxLength: 250 }] : []
    });

    if (!valResult.isValid) {
      displayFormErrors(form, valResult.errors);
      return;
    }

    // Asset date overlap validation (US-11, US-13)
    const overlapCheck = LeaseService.checkAssetOverlap(assetId, startDate, endDate, isEdit ? existingLease.id : null);
    if (overlapCheck.conflict) {
      displayFormErrors(form, {
        assetId: `Asset is already contracted under lease ${overlapCheck.conflictingLease.id} (${overlapCheck.conflictingLease.startDate} to ${overlapCheck.conflictingLease.endDate}).`
      });
      return;
    }

    if (isEdit) {
      const derivedStatus = LeaseService.deriveStatus({
        ...existingLease,
        startDate,
        endDate
      });

      Store.update('leases', existingLease.id, {
        startDate,
        endDate,
        status: derivedStatus
      }, reason);

      LeaseService.refreshAllStatuses();
      NotificationService.generateAlerts();

      Toast.success(`Lease ${existingLease.id} amended and status synchronized.`);
      router.navigate(`/lease-detail?id=${existingLease.id}`);
    } else {
      const newLease = Store.create('leases', {
        customerId,
        assetId,
        startDate,
        endDate,
        status: CONFIG.LEASE_STATUS.ACTIVE,
        ownerUserId: user.id,
        actualReturnDate: null,
        returnCondition: null,
        closedAt: null
      }, 'LSE', 'Created new lease');

      // Update asset status to Leased
      Store.update('assets', assetId, { status: CONFIG.ASSET_STATUS.LEASED }, `Leased under ${newLease.id}`);

      // Auto-initialize Base Lease Charge if asset has a default rate configured (Option 1)
      const selectedAsset = Store.get('assets', assetId);
      if (selectedAsset && Number(selectedAsset.defaultRate) > 0) {
        Store.create('charges', {
          leaseId: newLease.id,
          chargeType: 'Base Lease Rate',
          rate: Number(selectedAsset.defaultRate),
          currency: 'USD',
          frequency: selectedAsset.defaultFrequency || 'Monthly',
          effectiveDate: newLease.startDate
        }, 'CHG', `Auto-initialized base charge from asset ${selectedAsset.name} default rate`);
      }

      Toast.success(`Lease ${newLease.id} created successfully with default rate schedule.`);
      router.navigate(`/lease-detail?id=${newLease.id}`);
    }
  });
}
