/**
 * layout.js - Page Header helper
 */
export function createPageHeader({ title, subtitle = '', actions = [] }) {
  const header = document.createElement('div');
  header.className = 'page-header';

  const titleGroup = document.createElement('div');
  const h1 = document.createElement('h1');
  h1.className = 'page-header-title';
  h1.textContent = title;
  titleGroup.appendChild(h1);

  if (subtitle) {
    const p = document.createElement('p');
    p.className = 'page-header-subtitle';
    p.textContent = subtitle;
    titleGroup.appendChild(p);
  }

  const actionsGroup = document.createElement('div');
  actionsGroup.className = 'page-header-actions';

  actions.forEach(act => {
    const btn = document.createElement('button');
    btn.className = `btn ${act.class || 'btn-secondary'}`;
    btn.textContent = act.label;
    if (act.onClick) btn.addEventListener('click', act.onClick);
    actionsGroup.appendChild(btn);
  });

  header.appendChild(titleGroup);
  header.appendChild(actionsGroup);
  return header;
}
