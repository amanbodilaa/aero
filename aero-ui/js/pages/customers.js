import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { canEdit } from '../core/permissions.js';
import { createPageHeader } from '../ui/layout.js';
import { createFilterBar } from '../ui/filters.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors } from '../ui/form.js';

export function init(root, { user }) {
  const container = root.querySelector('#customers-view-container');
  container.innerHTML = '';

  const editable = canEdit('customers', user.role);

  const header = createPageHeader({
    title: 'Customer Directory',
    subtitle: 'Aero Services partner accounts and contact management (US-06, US-07, US-08)',
    actions: editable ? [
      {
        label: '+ New Customer',
        class: 'btn-primary',
        onClick: () => openCustomerModal()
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
          { value: CONFIG.CUSTOMER_STATUS.ACTIVE, label: 'Active' },
          { value: CONFIG.CUSTOMER_STATUS.INACTIVE, label: 'Inactive' }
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
    { key: 'id', label: 'Customer ID', sortable: true },
    { key: 'name', label: 'Company / Name', sortable: true },
    { key: 'contactPerson', label: 'Primary Contact', sortable: true },
    { key: 'email', label: 'Email', sortable: true },
    { key: 'phone', label: 'Phone', sortable: false },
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

        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline';
        editBtn.textContent = 'Edit';
        editBtn.addEventListener('click', () => openCustomerModal(row));
        div.appendChild(editBtn);

        const isActive = row.status === CONFIG.CUSTOMER_STATUS.ACTIVE;
        const toggleBtn = document.createElement('button');
        toggleBtn.className = `btn btn-sm ${isActive ? 'btn-outline-danger' : 'btn-outline'}`;
        toggleBtn.textContent = isActive ? 'Deactivate' : 'Activate';

        toggleBtn.addEventListener('click', async () => {
          if (isActive) {
            // Check non-closed leases rule (US-08)
            const leases = Store.list('leases');
            const activeLeases = leases.filter(l => l.customerId === row.id && l.status !== CONFIG.LEASE_STATUS.CLOSED);

            if (activeLeases.length > 0) {
              await Modal.confirm({
                title: 'Cannot Deactivate Customer',
                message: `Customer "${row.name}" has ${activeLeases.length} active or pending lease(s) (${activeLeases.map(l => l.id).join(', ')}). All leases must be closed before deactivating.`,
                confirmText: 'Acknowledge',
                confirmClass: 'btn-secondary'
              });
              return;
            }
          }

          const confirmed = await Modal.confirm({
            title: `${isActive ? 'Deactivate' : 'Activate'} Customer`,
            message: `Are you sure you want to set status of "${row.name}" to ${isActive ? 'Inactive' : 'Active'}?`,
            confirmText: isActive ? 'Deactivate' : 'Activate',
            confirmClass: isActive ? 'btn-danger' : 'btn-primary'
          });

          if (confirmed) {
            const nextStatus = isActive ? CONFIG.CUSTOMER_STATUS.INACTIVE : CONFIG.CUSTOMER_STATUS.ACTIVE;
            Store.update('customers', row.id, { status: nextStatus }, `Customer status changed to ${nextStatus}`);
            Toast.success(`Customer ${row.name} is now ${nextStatus}.`);
            applyFilters();
          }
        });
        div.appendChild(toggleBtn);

        return div;
      }
    });
  }

  let table = null;

  function applyFilters() {
    let list = Store.list('customers');
    if (searchTerm) {
      list = list.filter(c =>
        c.name.toLowerCase().includes(searchTerm) ||
        c.id.toLowerCase().includes(searchTerm) ||
        c.email.toLowerCase().includes(searchTerm) ||
        (c.phone && c.phone.includes(searchTerm))
      );
    }
    if (statusFilter) {
      list = list.filter(c => c.status === statusFilter);
    }

    if (!table) {
      table = createDataTable({ columns, data: list });
      container.appendChild(table.element);
    } else {
      table.updateData(list);
    }
  }

  function openCustomerModal(existing = null) {
    const isEdit = !!existing;
    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <div class="form-group">
        <label class="form-label required">Customer / Organization Name</label>
        <input type="text" name="name" class="form-input" value="${existing ? existing.name : ''}" required />
      </div>
      <div class="form-group">
        <label class="form-label required">Contact Person</label>
        <input type="text" name="contactPerson" class="form-input" value="${existing ? existing.contactPerson : ''}" required />
      </div>
      <div class="form-group">
        <label class="form-label required">Email</label>
        <input type="email" name="email" class="form-input" value="${existing ? existing.email : ''}" required />
      </div>
      <div class="form-group">
        <label class="form-label required">Phone</label>
        <input type="tel" name="phone" class="form-input" value="${existing ? existing.phone : ''}" placeholder="+14155551234" required />
      </div>
      <div class="form-group">
        <label class="form-label">Address</label>
        <textarea name="address" class="form-textarea" rows="2">${existing && existing.address ? existing.address : ''}</textarea>
      </div>
    `;

    Modal.showForm({
      title: isEdit ? 'Edit Customer' : 'Add New Customer',
      contentNode: formNode,
      submitText: isEdit ? 'Save Changes' : 'Create Customer',
      onSubmit: async () => {
        const name = formNode.querySelector('[name="name"]').value.trim();
        const contactPerson = formNode.querySelector('[name="contactPerson"]').value.trim();
        const email = formNode.querySelector('[name="email"]').value.trim();
        const phone = formNode.querySelector('[name="phone"]').value.trim();
        const address = formNode.querySelector('[name="address"]').value.trim();

        const valResult = Validator.validate({ name, contactPerson, email, phone, address }, {
          name: [
            { required: true, message: 'Name is required' },
            { maxLength: 100 },
            {
              custom: (val) => {
                const customers = Store.list('customers');
                const dup = customers.find(c => c.name.toLowerCase() === val.toLowerCase() && c.email.toLowerCase() === email.toLowerCase() && (!isEdit || c.id !== existing.id));
                return dup ? 'Customer with identical name and email already exists.' : true;
              }
            }
          ],
          contactPerson: [{ required: true, message: 'Contact person is required' }, { maxLength: 80 }],
          email: [{ required: true, message: 'Email is required' }, { email: true }, { maxLength: 100 }],
          phone: [{ required: true, message: 'Phone is required' }, { phone: true }],
          address: [{ maxLength: 250 }]
        });

        if (!valResult.isValid) {
          displayFormErrors(formNode, valResult.errors);
          return false;
        }

        if (isEdit) {
          Store.update('customers', existing.id, { name, contactPerson, email, phone, address }, 'Updated customer profile');
          Toast.success(`Customer ${name} updated.`);
        } else {
          Store.create('customers', {
            name,
            contactPerson,
            email,
            phone,
            address,
            status: CONFIG.CUSTOMER_STATUS.ACTIVE
          }, 'CUS', 'Created new customer');
          Toast.success(`Customer ${name} added.`);
        }

        applyFilters();
        return true;
      }
    });
  }

  applyFilters();
}
