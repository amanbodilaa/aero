/**
 * main.js - Application entry point & shell initialization
 * User Stories: US-01 to US-32
 */
import { initializeSeedData } from './core/seed.js';
import { router } from './core/router.js';
import { Auth } from './core/auth.js';
import { ROUTES } from './core/permissions.js';
import { LeaseService } from './services/lease-service.js';
import { NotificationService } from './services/notification-service.js';
import { MonitorService } from './services/monitor.js';
import { getTodayDateString, setDemoDateOverride } from './core/clock.js';
import { Toast } from './ui/toast.js';

document.addEventListener('DOMContentLoaded', async () => {
  // 1. Initialize seed data if not present
  initializeSeedData();

  // 2. Initialize error monitoring
  MonitorService.init();

  // 3. Derive lease statuses and generate notifications for simulated date
  LeaseService.refreshAllStatuses();
  NotificationService.generateAlerts();

  // 4. Bind Header Shell Controls
  setupHeaderControls();

  // 5. Build dynamic sidebar navigation
  renderSidebar();

  // 6. Listen for auth & date changes to re-render navigation
  window.addEventListener('aero:route-changed', () => {
    updateHeaderUserDisplay();
    renderSidebar();
    updateNotificationBadge();
  });

  window.addEventListener('aero:date-changed', () => {
    LeaseService.refreshAllStatuses();
    NotificationService.generateAlerts();
    updateNotificationBadge();
    // Trigger route refresh to update views
    router.handleNavigation();
    Toast.info('Simulated system date updated. Statuses and alerts refreshed.');
  });

  // 7. Start router
  router.init();
});

function setupHeaderControls() {
  const clockInput = document.getElementById('demo-clock-input');
  const clockResetBtn = document.getElementById('demo-clock-reset-btn');
  const roleSelect = document.getElementById('demo-role-select');
  const logoutBtn = document.getElementById('logout-btn');
  const resetDataBtn = document.getElementById('reset-demo-data-btn');
  const sidebarToggleBtn = document.getElementById('sidebar-toggle-btn');
  const sidebar = document.getElementById('app-sidebar');

  // Clock input setup
  if (clockInput) {
    clockInput.value = getTodayDateString();
    clockInput.addEventListener('change', (e) => {
      setDemoDateOverride(e.target.value);
    });
  }

  if (clockResetBtn) {
    clockResetBtn.addEventListener('click', () => {
      setDemoDateOverride(null);
      if (clockInput) clockInput.value = getTodayDateString();
    });
  }

  // Demo Role Switcher
  if (roleSelect) {
    roleSelect.addEventListener('change', (e) => {
      const newRole = e.target.value;
      if (Auth.switchRole(newRole)) {
        Toast.success(`Switched active role to ${newRole}`);
        router.handleNavigation();
      }
    });
  }

  // Logout
  if (logoutBtn) {
    logoutBtn.addEventListener('click', () => {
      Auth.logout();
      router.navigate('/login');
    });
  }

  // Reset Demo Data
  if (resetDataBtn) {
    resetDataBtn.addEventListener('click', () => {
      if (confirm('Reset all demo data back to default initial seed? Current changes will be overwritten.')) {
        initializeSeedData(true);
        LeaseService.refreshAllStatuses();
        NotificationService.generateAlerts();
        Toast.success('Demo data restored to seed defaults.');
        router.handleNavigation();
      }
    });
  }

  // Sidebar mobile toggle
  if (sidebarToggleBtn && sidebar) {
    sidebarToggleBtn.addEventListener('click', () => {
      sidebar.classList.toggle('open');
    });
  }
}

function updateHeaderUserDisplay() {
  const user = Auth.getCurrentUser();
  const nameEl = document.getElementById('current-user-name');
  const roleEl = document.getElementById('current-user-role');
  const roleSelect = document.getElementById('demo-role-select');

  if (user) {
    if (nameEl) nameEl.textContent = user.name;
    if (roleEl) roleEl.textContent = user.role;
    if (roleSelect) roleSelect.value = user.role;
  }
}

function updateNotificationBadge() {
  const user = Auth.getCurrentUser();
  const badge = document.getElementById('header-notif-badge');
  if (!badge) return;

  if (user) {
    const unread = NotificationService.getUnreadCount(user.id);
    if (unread > 0) {
      badge.textContent = unread > 99 ? '99+' : unread;
      badge.classList.remove('hidden');
    } else {
      badge.classList.add('hidden');
    }
  } else {
    badge.classList.add('hidden');
  }
}

function renderSidebar() {
  const nav = document.getElementById('sidebar-nav');
  if (!nav) return;

  const user = Auth.getCurrentUser();
  if (!user) {
    nav.innerHTML = '';
    return;
  }

  // Group visible routes by group name
  const groups = {};
  ROUTES.forEach(r => {
    if (r.group && r.roles && r.roles.includes(user.role)) {
      if (!groups[r.group]) groups[r.group] = [];
      groups[r.group].push(r);
    }
  });

  nav.innerHTML = '';

  for (const [groupName, routes] of Object.entries(groups)) {
    const titleEl = document.createElement('div');
    titleEl.className = 'nav-group-title';
    titleEl.textContent = groupName;
    nav.appendChild(titleEl);

    routes.forEach(r => {
      const a = document.createElement('a');
      a.className = 'nav-item';
      a.href = '#' + r.path;

      const icon = document.createElement('span');
      icon.className = 'nav-item-icon';
      icon.textContent = r.icon || '▪';

      const label = document.createElement('span');
      label.textContent = r.title;

      a.appendChild(icon);
      a.appendChild(label);
      nav.appendChild(a);
    });
  }
}
