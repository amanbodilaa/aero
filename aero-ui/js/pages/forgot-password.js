import { Store } from '../core/store.js';
import { Toast } from '../ui/toast.js';

export function init(root) {
  const form = root.querySelector('#forgot-form');
  const emailInput = root.querySelector('#forgot-email');
  const simBox = root.querySelector('#simulated-email-box');
  const simAddr = root.querySelector('#simulated-email-addr');
  const simLink = root.querySelector('#simulated-reset-link');

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const email = emailInput.value.trim().toLowerCase();
    const users = Store.list('users');
    const user = users.find(u => u.email.toLowerCase() === email);

    // Standard message for security whether email exists or not
    Toast.info('If the account exists, password recovery instructions have been dispatched.');

    if (user) {
      simAddr.textContent = user.email;
      simLink.href = `#/reset-password?token=RST-${Date.now()}&email=${encodeURIComponent(user.email)}`;
      simBox.classList.remove('hidden');
    }
  });
}
