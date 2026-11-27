import { Store } from '../core/store.js';
import { displayFormErrors, clearFormErrors } from '../ui/form.js';
import { Toast } from '../ui/toast.js';

export function init(root, { params, router }) {
  const form = root.querySelector('#reset-form');
  const newPass = root.querySelector('#new-pass');
  const confirmPass = root.querySelector('#confirm-pass');
  const email = params.get('email');

  const chkLen = root.querySelector('#chk-len');
  const chkUp = root.querySelector('#chk-upper');
  const chkLow = root.querySelector('#chk-lower');
  const chkNum = root.querySelector('#chk-num');
  const chkSpec = root.querySelector('#chk-special');

  newPass.addEventListener('input', () => {
    const val = newPass.value;
    chkLen.style.color = val.length >= 8 ? 'var(--color-success)' : 'inherit';
    chkUp.style.color = /[A-Z]/.test(val) ? 'var(--color-success)' : 'inherit';
    chkLow.style.color = /[a-z]/.test(val) ? 'var(--color-success)' : 'inherit';
    chkNum.style.color = /[0-9]/.test(val) ? 'var(--color-success)' : 'inherit';
    chkSpec.style.color = /[^A-Za-z0-9]/.test(val) ? 'var(--color-success)' : 'inherit';
  });

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    clearFormErrors(form);

    const p1 = newPass.value;
    const p2 = confirmPass.value;

    if (p1 !== p2) {
      displayFormErrors(form, { confirmPassword: 'Passwords do not match.' });
      return;
    }

    if (p1.length < 8 || !/[A-Z]/.test(p1) || !/[a-z]/.test(p1) || !/[0-9]/.test(p1) || !/[^A-Za-z0-9]/.test(p1)) {
      displayFormErrors(form, { newPassword: 'Password does not meet required policy.' });
      return;
    }

    if (!email) {
      Toast.error('Invalid password reset token session.');
      return;
    }

    const users = Store.list('users');
    const user = users.find(u => u.email.toLowerCase() === email.toLowerCase());
    if (user) {
      Store.update('users', user.id, { password: p1 }, 'Password reset completed');
      Toast.success('Password successfully updated! You can now log in.');
      router.navigate('/login');
    }
  });
}
