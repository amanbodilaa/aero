import { Auth } from '../core/auth.js';
import { getDefaultLandingPath } from '../core/permissions.js';

export function init(root, { router }) {
  const btn = root.querySelector('#access-home-btn');
  btn.addEventListener('click', () => {
    const user = Auth.getCurrentUser();
    router.navigate(getDefaultLandingPath(user ? user.role : null));
  });
}
