/**
 * notification-service.js - Alert generation and notification management
 * User Stories: US-20
 */
import { CONFIG } from '../core/config.js';
import { Store } from '../core/store.js';
import { getTodayDateString } from '../core/clock.js';

export const NotificationService = {
  generateAlerts() {
    const leases = Store.list('leases');
    const existing = Store.list('notifications');
    const todayStr = getTodayDateString();
    const today = new Date(todayStr + 'T00:00:00');

    let createdCount = 0;

    for (const l of leases) {
      if (l.status === CONFIG.LEASE_STATUS.CLOSED || l.status === CONFIG.LEASE_STATUS.DRAFT) {
        continue;
      }

      const endDate = new Date(l.endDate + 'T00:00:00');
      const diffDays = Math.ceil((endDate.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));

      let alertType = null;
      let alertMsg = '';

      if (diffDays < 0) {
        alertType = CONFIG.NOTIFICATION_TYPES.OVERDUE;
        alertMsg = `Lease ${l.id} is overdue by ${Math.abs(diffDays)} day(s). Asset requires immediate return or renewal.`;
      } else if (diffDays === 30) {
        alertType = CONFIG.NOTIFICATION_TYPES.UPCOMING_30;
        alertMsg = `Lease ${l.id} expires in 30 days (${l.endDate}). Review renewal options.`;
      } else if (diffDays === 15) {
        alertType = CONFIG.NOTIFICATION_TYPES.UPCOMING_15;
        alertMsg = `Lease ${l.id} expires in 15 days (${l.endDate}). Prepare return or renewal actions.`;
      } else if (diffDays === 7) {
        alertType = CONFIG.NOTIFICATION_TYPES.UPCOMING_7;
        alertMsg = `Lease ${l.id} expires in 7 days (${l.endDate}). Urgent return inspection coordination required.`;
      }

      if (alertType) {
        const dedupeKey = `${l.id}_${alertType}_${todayStr}`;
        const alreadyExists = existing.some(n => n.dedupeKey === dedupeKey);

        if (!alreadyExists) {
          Store.create('notifications', {
            leaseId: l.id,
            type: alertType,
            eventDate: todayStr,
            message: alertMsg,
            recipientRoles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.BUSINESS_MANAGER],
            readByUserIds: [],
            dedupeKey
          }, 'NTF', `Generated ${alertType} notification for ${l.id}`);
          createdCount++;
        }
      }
    }

    return createdCount;
  },

  getUnreadCount(userId) {
    const list = Store.list('notifications');
    return list.filter(n => !n.readByUserIds.includes(userId)).length;
  },

  markAsRead(notificationId, userId) {
    const notif = Store.get('notifications', notificationId);
    if (!notif) return;
    if (!notif.readByUserIds.includes(userId)) {
      const updated = [...notif.readByUserIds, userId];
      Store.update('notifications', notificationId, { readByUserIds: updated }, 'Marked notification as read');
    }
  },

  markAllAsRead(userId) {
    const list = Store.list('notifications');
    list.forEach(n => {
      if (!n.readByUserIds.includes(userId)) {
        Store.update('notifications', n.id, {
          readByUserIds: [...n.readByUserIds, userId]
        }, 'Marked all notifications as read');
      }
    });
  }
};
