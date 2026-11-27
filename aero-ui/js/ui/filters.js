/**
 * filters.js - Standard Filter Bar generator
 */
export function createFilterBar({ onSearch, controls = [] }) {
  const bar = document.createElement('div');
  bar.className = 'filter-bar';

  if (onSearch) {
    const searchInput = document.createElement('input');
    searchInput.type = 'search';
    searchInput.className = 'form-input form-input-sm';
    searchInput.placeholder = 'Search records...';
    searchInput.style.maxWidth = '260px';
    searchInput.addEventListener('input', (e) => onSearch(e.target.value));
    bar.appendChild(searchInput);
  }

  controls.forEach(ctrl => {
    const group = document.createElement('div');
    group.className = 'form-group mb-0';
    group.style.marginBottom = '0';
    group.style.display = 'flex';
    group.style.alignItems = 'center';
    group.style.gap = '6px';

    if (ctrl.label) {
      const lbl = document.createElement('label');
      lbl.className = 'form-label';
      lbl.textContent = ctrl.label;
      group.appendChild(lbl);
    }

    if (ctrl.type === 'select') {
      const sel = document.createElement('select');
      sel.className = 'form-select form-select-sm';
      ctrl.options.forEach(opt => {
        const o = document.createElement('option');
        o.value = opt.value;
        o.textContent = opt.label;
        sel.appendChild(o);
      });
      sel.addEventListener('change', (e) => ctrl.onChange(e.target.value));
      group.appendChild(sel);
    } else if (ctrl.type === 'date') {
      const input = document.createElement('input');
      input.type = 'date';
      input.className = 'form-input form-input-sm';
      if (ctrl.name) input.name = ctrl.name;
      if (ctrl.min) input.min = ctrl.min;
      if (ctrl.max) input.max = ctrl.max;
      if (ctrl.value) input.value = ctrl.value;
      input.addEventListener('change', (e) => ctrl.onChange(e.target.value));
      group.appendChild(input);
    }

    bar.appendChild(group);
  });

  return bar;
}
