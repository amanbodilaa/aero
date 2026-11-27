/**
 * auth.js - Authentication & Session State
 * User Stories: US-01, US-02, US-04
 */
import { CONFIG } from './config.js';
import { Store } from './store.js';
import { logAudit } from './audit.js';

const SESSION_KEY = 'aero.current_user';

export const Auth = {
  getCurrentUser() {
    const raw = sessionStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
  },

  isAuthenticated() {
    return !!this.getCurrentUser();
  },

  login(email, password) {
    const users = Store.list('users');
    const user = users.find(u => u.email.toLowerCase() === email.trim().toLowerCase());

    // Single generic error message for security (US-01)
    const GENERIC_ERROR = 'Invalid email or password.';

    if (!user) {
      logAudit({
        action: 'LOGIN_FAILURE',
        entityType: 'auth',
        entityId: email,
        reason: 'User not found'
      });
      return { success: false, error: GENERIC_ERROR };
    }

    if (user.status !== CONFIG.USER_STATUS.ACTIVE) {
      logAudit({
        action: 'LOGIN_FAILURE',
        entityType: 'auth',
        entityId: user.id,
        reason: 'User account is inactive'
      });
      return { success: false, error: GENERIC_ERROR };
    }

    if (user.password !== password) {
      logAudit({
        action: 'LOGIN_FAILURE',
        entityType: 'auth',
        entityId: user.id,
        reason: 'Incorrect password'
      });
      return { success: false, error: GENERIC_ERROR };
    }

    // Login success
    const sessionUser = {
      id: user.id,
      name: user.name,
      email: user.email,
      role: user.role
    };

    sessionStorage.setItem(SESSION_KEY, JSON.stringify(sessionUser));

    logAudit({
      action: 'LOGIN_SUCCESS',
      entityType: 'auth',
      entityId: user.id,
      reason: 'Standard credentials login'
    });

    return { success: true, user: sessionUser };
  },

  switchRole(targetRole) {
    const users = Store.list('users');
    const match = users.find(u => u.role === targetRole && u.status === CONFIG.USER_STATUS.ACTIVE);
    if (!match) return false;

    const sessionUser = {
      id: match.id,
      name: match.name,
      email: match.email,
      role: match.role
    };

    sessionStorage.setItem(SESSION_KEY, JSON.stringify(sessionUser));

    logAudit({
      action: 'ROLE_SWITCH',
      entityType: 'auth',
      entityId: match.id,
      reason: `Switched demo active role to ${targetRole}`
    });

    return true;
  },

  logout() {
    const user = this.getCurrentUser();
    if (user) {
      logAudit({
        action: 'LOGOUT',
        entityType: 'auth',
        entityId: user.id,
        reason: 'User signed out'
      });
    }
    sessionStorage.removeItem(SESSION_KEY);
  }
};
