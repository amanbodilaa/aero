/**
 * monitor.js - System error logging and uptime calculation
 * User Stories: US-32
 */
import { Store } from '../core/store.js';

export const MonitorService = {
  init() {
    window.addEventListener('error', (event) => {
      this.logError('WindowError', 'Error', event.message || 'Script error');
    });

    window.addEventListener('unhandledrejection', (event) => {
      this.logError('PromiseRejection', 'Warning', event.reason ? String(event.reason) : 'Unhandled promise rejection');
    });
  },

  logError(module, severity, message) {
    const logs = Store.list('error_logs');
    const newLog = {
      id: 'ERR-' + String(logs.length + 1).padStart(4, '0'),
      timestamp: new Date().toISOString(),
      module,
      severity,
      message
    };
    logs.unshift(newLog);
    Store.saveRaw('error_logs', logs);
  },

  calculateAvailability(periodDays = 30) {
    const downtime = Store.list('downtime_events');
    const totalMinutes = periodDays * 24 * 60;
    const downtimeMinutes = downtime.reduce((sum, d) => sum + (d.durationMinutes || 0), 0);
    const uptimeMinutes = Math.max(0, totalMinutes - downtimeMinutes);
    const availabilityPct = Math.round((uptimeMinutes / totalMinutes) * 10000) / 100;

    return {
      totalMinutes,
      downtimeMinutes,
      uptimeMinutes,
      availabilityPct
    };
  }
};
