/**
 * router.js - Hash-based Client-side Router and Route Guard
 * User Stories: US-01, US-04
 */
import { ROUTES, canAccessRoute, getDefaultLandingPath } from './permissions.js';
import { Auth } from './auth.js';
import { logAudit } from './audit.js';
import { LeaseService } from '../services/lease-service.js';

class Router {
  constructor() {
    this.currentRoute = null;
    this.currentPageModule = null;
    this.viewCache = new Map();
  }

  init() {
    window.addEventListener('hashchange', () => this.handleNavigation());
    this.handleNavigation();
  }

  navigate(path) {
    window.location.hash = '#' + path;
  }

  parseHash() {
    const hash = window.location.hash.slice(1) || '';
    const [pathPart, queryPart] = hash.split('?');
    const path = pathPart.startsWith('/') ? pathPart : '/' + pathPart;
    const params = new URLSearchParams(queryPart || '');
    return { path, params };
  }

  async handleNavigation() {
    const { path, params } = this.parseHash();
    const user = Auth.getCurrentUser();

    // Default root redirection
    if (!path || path === '/') {
      if (user) {
        this.navigate(getDefaultLandingPath(user.role));
      } else {
        this.navigate('/login');
      }
      return;
    }

    let route = ROUTES.find(r => r.path === path);

    if (!route) {
      route = ROUTES.find(r => r.path === '/not-found');
    }

    // Route Guard & Permissions Check (US-04)
    if (!route.public) {
      if (!user) {
        this.navigate('/login');
        return;
      }
      if (!canAccessRoute(route, user.role)) {
        logAudit({
          action: 'ACCESS_DENIED',
          entityType: 'route',
          entityId: route.path,
          reason: `Role ${user.role} attempted unauthorized navigation to ${route.path}`
        });
        this.navigate('/access-denied');
        return;
      }
    }

    // Prevent authenticated users from staying on login page
    if (route.path === '/login' && user) {
      this.navigate(getDefaultLandingPath(user.role));
      return;
    }

    // Sync lease statuses so all views (Operations, Finance, Management) see updated states
    if (user) {
      try {
        LeaseService.refreshAllStatuses();
      } catch (e) {
        console.warn('Status sync error:', e);
      }
    }

    await this.renderRoute(route, params, user);
  }

  async renderRoute(route, params, user) {
    const viewRoot = document.getElementById('view-root');
    const appBody = document.body;

    // Destroy previous module if present
    if (this.currentPageModule && typeof this.currentPageModule.destroy === 'function') {
      try {
        this.currentPageModule.destroy();
      } catch (err) {
        console.error('Error destroying page module:', err);
      }
    }

    // Toggle auth view layout classes
    const isAuthView = route.public && (route.path === '/login' || route.path === '/forgot-password' || route.path === '/reset-password');
    if (isAuthView) {
      appBody.classList.add('auth-view');
    } else {
      appBody.classList.remove('auth-view');
    }

    // Fetch view fragment
    let html = this.viewCache.get(route.view);
    if (!html) {
      try {
        const resp = await fetch('views/' + route.view);
        if (!resp.ok) throw new Error(`Failed to load view fragment: views/${route.view}`);
        html = await resp.text();
        this.viewCache.set(route.view, html);
      } catch (e) {
        console.error(e);
        viewRoot.innerHTML = `<div class="card p-4"><h3>Error Loading View</h3><p>${e.message}</p></div>`;
        return;
      }
    }

    // Inject fragment
    viewRoot.innerHTML = html;
    document.title = `${route.title} - Aero Cost Optimization`;

    // Load and init page module
    try {
      const pageModule = await import('../pages/' + route.module);
      this.currentPageModule = pageModule;
      if (typeof pageModule.init === 'function') {
        pageModule.init(viewRoot, { params, user, router: this });
      }
    } catch (err) {
      console.error(`Failed to initialize module: js/pages/${route.module}`, err);
    }

    // Update active nav item
    this.updateSidebarNav(route.path);
    window.dispatchEvent(new CustomEvent('aero:route-changed', { detail: { route, user } }));
  }

  updateSidebarNav(currentPath) {
    const navItems = document.querySelectorAll('.nav-item');
    navItems.forEach(item => {
      if (item.getAttribute('href') === '#' + currentPath) {
        item.classList.add('active');
      } else {
        item.classList.remove('active');
      }
    });
  }
}

export const router = new Router();
