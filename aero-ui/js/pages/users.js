import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { createPageHeader } from '../ui/layout.js';
import { createDataTable } from '../ui/table.js';
import { createBadge } from '../ui/badge.js';
import { Modal } from '../ui/modal.js';
import { Toast } from '../ui/toast.js';
import { Validator } from '../ui/validator.js';
import { displayFormErrors } from '../ui/form.js';

export function init(root, { user }) {
  const container = root.querySelector('#users-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'User Management',
    subtitle: 'System user onboarding, role assignments, and account status (US-02, US-03)',
    actions: [
      {
        label: '+ Add User',
        class: 'btn-primary',
        onClick: () => openUserModal()
      }
    ]
  });
  container.appendChild(header);

  const columns = [
    { key: 'id', label: 'User ID', sortable: true },
    { key: 'name', label: 'Full Name', sortable: true },
    { key: 'email', label: 'Email', sortable: true },
    { key: 'role', label: 'Assigned Role', sortable: true },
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

        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline';
        editBtn.textContent = 'Edit';
        editBtn.addEventListener('click', () => openUserModal(row));
        div.appendChild(editBtn);

        const toggleBtn = document.createElement('button');
        const isSelf = row.id === user.id;
        const isActive = row.status === CONFIG.USER_STATUS.ACTIVE;

        toggleBtn.className = `btn btn-sm ${isActive ? 'btn-outline-danger' : 'btn-outline'}`;
        toggleBtn.textContent = isActive ? 'Deactivate' : 'Activate';
        if (isSelf && isActive) {
          toggleBtn.disabled = true;
          toggleBtn.title = 'You cannot deactivate your own active session.';
        }

        toggleBtn.addEventListener('click', async () => {
          const actionWord = isActive ? 'deactivate' : 'activate';
          const confirmed = await Modal.confirm({
            title: `${isActive ? 'Deactivate' : 'Activate'} User`,
            message: `Are you sure you want to ${actionWord} account for ${row.name} (${row.email})?`,
            confirmText: isActive ? 'Deactivate' : 'Activate',
            confirmClass: isActive ? 'btn-danger' : 'btn-primary'
          });

          if (confirmed) {
            const nextStatus = isActive ? CONFIG.USER_STATUS.INACTIVE : CONFIG.USER_STATUS.ACTIVE;
            Store.update('users', row.id, { status: nextStatus }, `User account status changed to ${nextStatus}`);
            Toast.success(`User ${row.name} is now ${nextStatus}.`);
            refreshTable();
          }
        });
        div.appendChild(toggleBtn);

        return div;
      }
    }
  ];

  let table = null;

  function refreshTable() {
    const data = Store.list('users');
    if (!table) {
      table = createDataTable({ columns, data });
      container.appendChild(table.element);
    } else {
      table.updateData(data);
    }
  }

  function openUserModal(existing = null) {
    const isEdit = !!existing;
    const formNode = document.createElement('div');
    formNode.innerHTML = `
      <div class="form-group">
        <label class="form-label required">Full Name</label>
        <input type="text" name="name" class="form-input" value="${existing ? existing.name : ''}" placeholder="e.g. Sarah Flight" required />
        <small class="text-muted">Personal name (letters, spaces, hyphens, and apostrophes; numbers are not allowed)</small>
      </div>
      <div class="form-group">
        <label class="form-label required">Email</label>
        <input type="email" name="email" class="form-input" value="${existing ? existing.email : ''}" placeholder="user@aero.local" required />
      </div>
      <div class="form-group">
        <label class="form-label required">Role</label>
        <select name="role" class="form-select">
          ${Object.values(CONFIG.ROLES).map(r => `<option value="${r}" ${existing && existing.role === r ? 'selected' : ''}>${r}</option>`).join('')}
        </select>
      </div>
    `;

    Modal.showForm({
      title: isEdit ? 'Edit User Account' : 'Create New User Account',
      contentNode: formNode,
      submitText: isEdit ? 'Save Changes' : 'Create User',
      onSubmit: async () => {
        const name = formNode.querySelector('[name="name"]').value.trim();
        const email = formNode.querySelector('[name="email"]').value.trim();
        const role = formNode.querySelector('[name="role"]').value;

        const valResult = Validator.validate({ name, email }, {
          name: [
            { required: true, message: 'Full name is required.' },
            { personName: true, message: 'User name must only contain letters, spaces, hyphens, and apostrophes (numbers are not allowed).' },
            { maxLength: 100 }
          ],
          email: [
            { required: true, message: 'Email is required.' },
            { email: true, message: 'Please enter a valid email address.' },
            {
              custom: (val) => {
                const users = Store.list('users');
                const dup = users.find(u => u.email.toLowerCase() === val.toLowerCase() && (!isEdit || u.id !== existing.id));
                return dup ? 'Email address is already in use.' : true;
              }
            }
          ]
        });

        if (!valResult.isValid) {
          displayFormErrors(formNode, valResult.errors);
          return false;
        }

        if (isEdit) {
          Store.update('users', existing.id, { name, email, role }, 'Updated user details and role');
          Toast.success(`User ${name} updated.`);
        } else {
          Store.create('users', {
            name,
            email,
            role,
            status: CONFIG.USER_STATUS.ACTIVE,
            password: 'AeroDemo@2026!'
          }, 'USR', 'Created new user');
          Toast.success(`User ${name} created successfully.`);
        }

        refreshTable();
        return true;
      }
    });
  }

  refreshTable();
}
