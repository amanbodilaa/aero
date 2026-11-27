/**
 * permissions.js - Role-Based Access Control and Route Matrix
 * User Stories: US-04
 */
import { CONFIG } from './config.js';

export const ROUTES = [
  // Public Auth
  { path: '/login', view: 'login.html', module: 'login.js', roles: null, title: 'Login', public: true },
  { path: '/forgot-password', view: 'forgot-password.html', module: 'forgot-password.js', roles: null, title: 'Forgot Password', public: true },
  { path: '/reset-password', view: 'reset-password.html', module: 'reset-password.js', roles: null, title: 'Reset Password', public: true },
  { path: '/access-denied', view: 'access-denied.html', module: 'access-denied.js', roles: null, title: 'Access Denied', public: false },
  { path: '/not-found', view: 'not-found.html', module: 'not-found.js', roles: null, title: 'Page Not Found', public: true },

  // Dashboards
  { path: '/dashboard-operations', view: 'dashboard-operations.html', module: 'dashboard-operations.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Operations Dashboard', group: 'Dashboards', icon: '📊' },
  { path: '/dashboard-finance', view: 'dashboard-finance.html', module: 'dashboard-finance.js', roles: [CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Finance Dashboard', group: 'Dashboards', icon: '💳' },
  { path: '/dashboard-management', view: 'dashboard-management.html', module: 'dashboard-management.js', roles: [CONFIG.ROLES.BUSINESS_MANAGER], title: 'Management Dashboard', group: 'Dashboards', icon: '📈' },

  // Operations
  { path: '/customers', view: 'customers.html', module: 'customers.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Customers', group: 'Operations', icon: '🏢' },
  { path: '/assets', view: 'assets.html', module: 'assets.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Assets', group: 'Operations', icon: '✈️' },
  { path: '/leases', view: 'leases.html', module: 'leases.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Leases', group: 'Operations', icon: '📄' },
  { path: '/lease-form', view: 'lease-form.html', module: 'lease-form.js', roles: [CONFIG.ROLES.OPERATIONS], title: 'Lease Editor', group: null },
  { path: '/lease-detail', view: 'lease-detail.html', module: 'lease-detail.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Lease Details', group: null },
  { path: '/overdue', view: 'overdue.html', module: 'overdue.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Overdue Leases', group: 'Operations', icon: '⚠️' },
  { path: '/notifications', view: 'notifications.html', module: 'notifications.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Notifications', group: 'Operations', icon: '🔔' },
  { path: '/utilization', view: 'utilization.html', module: 'utilization.js', roles: [CONFIG.ROLES.OPERATIONS, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Asset Utilization', group: 'Operations', icon: '⏱️' },

  // Finance
  { path: '/charges', view: 'charges.html', module: 'charges.js', roles: [CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Lease Charges', group: 'Finance', icon: '💲' },
  { path: '/billing', view: 'billing.html', module: 'billing.js', roles: [CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Billing Records', group: 'Finance', icon: '📑' },
  { path: '/billing-pending', view: 'billing-pending.html', module: 'billing-pending.js', roles: [CONFIG.ROLES.FINANCE, CONFIG.ROLES.BUSINESS_MANAGER], title: 'Pending Billing', group: 'Finance', icon: '⏳' },

  // Admin
  { path: '/users', view: 'users.html', module: 'users.js', roles: [CONFIG.ROLES.ADMIN], title: 'User Management', group: 'Administration', icon: '👥' },
  { path: '/audit', view: 'audit.html', module: 'audit.js', roles: [CONFIG.ROLES.ADMIN], title: 'Audit History', group: 'Administration', icon: '🛡️' },
  { path: '/monitoring', view: 'monitoring.html', module: 'monitoring.js', roles: [CONFIG.ROLES.ADMIN], title: 'System Monitoring', group: 'Administration', icon: '🖥️' }
];

export function getDefaultLandingPath(role) {
  switch (role) {
    case CONFIG.ROLES.ADMIN: return '/users';
    case CONFIG.ROLES.OPERATIONS: return '/dashboard-operations';
    case CONFIG.ROLES.FINANCE: return '/dashboard-finance';
    case CONFIG.ROLES.BUSINESS_MANAGER: return '/dashboard-management';
    default: return '/login';
  }
}

export function canAccessRoute(route, role) {
  if (route.public) return true;
  if (!role) return false;
  if (!route.roles) return true;
  return route.roles.includes(role);
}

export function canEdit(moduleName, role) {
  switch (moduleName) {
    case 'users': return role === CONFIG.ROLES.ADMIN;
    case 'customers':
    case 'assets':
    case 'leases':
    case 'documents': return role === CONFIG.ROLES.OPERATIONS;
    case 'charges':
    case 'billing': return role === CONFIG.ROLES.FINANCE;
    default: return false;
  }
}
