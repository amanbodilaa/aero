import { Auth } from '../core/auth.js';
import { getDefaultLandingPath } from '../core/permissions.js';
import { displayFormErrors, clearFormErrors } from '../ui/form.js';
import { Toast } from '../ui/toast.js';

export function init(root, { router }) {
  const form = root.querySelector('#login-form');
  const emailInput = root.querySelector('#login-email');
  const passInput = root.querySelector('#login-password');
  const toggleBtn = root.querySelector('#toggle-password-btn');

  toggleBtn.addEventListener('click', () => {
    if (passInput.type === 'password') {
      passInput.type = 'text';
      toggleBtn.textContent = 'Hide';
    } else {
      passInput.type = 'password';
      toggleBtn.textContent = 'Show';
    }
  });

  // Demo Chips
  root.querySelectorAll('.demo-chip').forEach(chip => {
    chip.addEventListener('click', () => {
      emailInput.value = chip.dataset.email;
      passInput.value = chip.dataset.pass;
      clearFormErrors(form);
    });
  });

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    clearFormErrors(form);

    const email = emailInput.value.trim();
    const pass = passInput.value;

    if (!email || !pass) {
      displayFormErrors(form, {
        email: !email ? 'Email is required' : null,
        password: !pass ? 'Password is required' : null
      });
      return;
    }

    const result = Auth.login(email, pass);
    if (result.success) {
      Toast.success(`Welcome back, ${result.user.name}`);
      router.navigate(getDefaultLandingPath(result.user.role));
    } else {
      displayFormErrors(form, { email: result.error });
    }
  });
}
