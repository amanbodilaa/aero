import { Auth } from '../core/auth.js';
import { getDefaultLandingPath } from '../core/permissions.js';

export function init(root, { router }) {
  root.querySelector('#not-found-home-btn').addEventListener('click', () => {
    const user = Auth.getCurrentUser();
    router.navigate(getDefaultLandingPath(user ? user.role : null));
  });
}
