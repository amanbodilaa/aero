import { Store } from '../core/store.js';
import { NotificationService } from '../services/notification-service.js';
import { createPageHeader } from '../ui/layout.js';
import { formatDateDisplay } from '../core/clock.js';
import { Toast } from '../ui/toast.js';

export function init(root, { user, router }) {
  const container = root.querySelector('#notifications-view-container');
  container.innerHTML = '';

  const header = createPageHeader({
    title: 'Notifications & Contract Alerts',
    subtitle: 'Proactive milestone reminders (30, 15, 7 days) and overdue enforcement alerts (US-20)',
    actions: [
      {
        label: 'Mark All as Read',
        class: 'btn-secondary',
        onClick: () => {
          NotificationService.markAllAsRead(user.id);
          Toast.success('All notifications marked as read.');
          renderList();
        }
      }
    ]
  });
  container.appendChild(header);

  const listCard = document.createElement('div');
  listCard.className = 'card';
  container.appendChild(listCard);

  function renderList() {
    const list = Store.list('notifications');
    if (list.length === 0) {
      listCard.innerHTML = '<div class="empty-state"><div class="empty-state-title">No notifications currently generated.</div></div>';
      return;
    }

    listCard.innerHTML = `
      <div class="table-responsive">
        <table class="data-table">
          <thead>
            <tr><th>Date</th><th>Alert Type</th><th>Message</th><th>Target Lease</th><th>Status</th><th>Actions</th></tr>
          </thead>
          <tbody>
            ${list.map(n => {
              const isRead = n.readByUserIds.includes(user.id);
              return `
                <tr style="background: ${isRead ? 'transparent' : 'var(--color-info-bg)'}">
                  <td>${formatDateDisplay(n.eventDate)}</td>
                  <td><span class="badge ${n.type.includes('Overdue') ? 'badge-overdue' : 'badge-due'}">${n.type}</span></td>
                  <td><strong>${n.message}</strong></td>
                  <td><a href="#/lease-detail?id=${n.leaseId}">${n.leaseId}</a></td>
                  <td>${isRead ? '<span class="text-muted">Read</span>' : '<strong style="color: var(--color-primary)">Unread</strong>'}</td>
                  <td>
                    ${!isRead ? `<button class="btn btn-sm btn-ghost mark-read-btn" data-id="${n.id}">Mark Read</button>` : ''}
                  </td>
                </tr>
              `;
            }).join('')}
          </tbody>
        </table>
      </div>
    `;

    listCard.querySelectorAll('.mark-read-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        NotificationService.markAsRead(btn.dataset.id, user.id);
        renderList();
      });
    });
  }

  renderList();
}
