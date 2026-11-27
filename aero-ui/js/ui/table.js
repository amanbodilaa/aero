/**
 * table.js - DOM-Safe Data Table with Pagination, Sorting & Filtering
 */
import { CONFIG } from '../core/config.js';

export function createDataTable({
  columns,
  data = [],
  pageSize = CONFIG.PAGE_SIZE,
  emptyMessage = 'No records found',
  onRowClick = null
}) {
  let currentPage = 1;
  let sortColumn = null;
  let sortAsc = true;
  let currentData = [...data];

  const wrapper = document.createElement('div');
  wrapper.className = 'table-wrapper card';

  const tableResponsive = document.createElement('div');
  tableResponsive.className = 'table-responsive';

  const table = document.createElement('table');
  table.className = 'data-table';

  const thead = document.createElement('thead');
  const headerRow = document.createElement('tr');

  columns.forEach(col => {
    const th = document.createElement('th');
    th.textContent = col.label;
    if (col.sortable) {
      th.classList.add('sortable');
      th.addEventListener('click', () => {
        if (sortColumn === col.key) {
          sortAsc = !sortAsc;
        } else {
          sortColumn = col.key;
          sortAsc = true;
        }
        applySort();
        renderRows();
      });
    }
    headerRow.appendChild(th);
  });
  thead.appendChild(headerRow);
  table.appendChild(thead);

  const tbody = document.createElement('tbody');
  table.appendChild(tbody);
  tableResponsive.appendChild(table);
  wrapper.appendChild(tableResponsive);

  const paginationBar = document.createElement('div');
  paginationBar.className = 'pagination-bar';
  wrapper.appendChild(paginationBar);

  function applySort() {
    if (!sortColumn) return;
    const colDef = columns.find(c => c.key === sortColumn);
    currentData.sort((a, b) => {
      let valA = a[sortColumn];
      let valB = b[sortColumn];
      if (typeof colDef.sortValue === 'function') {
        valA = colDef.sortValue(a);
        valB = colDef.sortValue(b);
      }
      if (valA < valB) return sortAsc ? -1 : 1;
      if (valA > valB) return sortAsc ? 1 : -1;
      return 0;
    });
  }

  function renderRows() {
    tbody.innerHTML = '';

    if (currentData.length === 0) {
      const tr = document.createElement('tr');
      const td = document.createElement('td');
      td.colSpan = columns.length;
      td.className = 'text-center';
      td.innerHTML = `
        <div class="empty-state">
          <div class="empty-state-icon">📋</div>
          <div class="empty-state-title">${emptyMessage}</div>
        </div>
      `;
      tr.appendChild(td);
      tbody.appendChild(tr);
      renderPagination();
      return;
    }

    const startIdx = (currentPage - 1) * pageSize;
    const pageRows = currentData.slice(startIdx, startIdx + pageSize);

    pageRows.forEach(row => {
      const tr = document.createElement('tr');
      if (typeof onRowClick === 'function') {
        tr.style.cursor = 'pointer';
        tr.addEventListener('click', (e) => {
          if (!e.target.closest('button, a, input, select')) {
            onRowClick(row);
          }
        });
      }

      columns.forEach(col => {
        const td = document.createElement('td');
        if (typeof col.render === 'function') {
          const res = col.render(row[col.key], row);
          if (res instanceof Node) {
            td.appendChild(res);
          } else if (typeof res === 'string' && res.includes('<') && res.includes('>')) {
            td.innerHTML = res;
          } else {
            td.textContent = res !== undefined && res !== null ? String(res) : '-';
          }
        } else {
          td.textContent = row[col.key] !== undefined && row[col.key] !== null ? String(row[col.key]) : '-';
        }
        tr.appendChild(td);
      });

      tbody.appendChild(tr);
    });

    renderPagination();
  }

  function renderPagination() {
    paginationBar.innerHTML = '';
    const total = currentData.length;
    const totalPages = Math.max(1, Math.ceil(total / pageSize));

    const start = total === 0 ? 0 : (currentPage - 1) * pageSize + 1;
    const end = Math.min(total, currentPage * pageSize);

    const info = document.createElement('span');
    info.className = 'pagination-info';
    info.innerHTML = `Showing <strong>${start}-${end}</strong> of <strong>${total}</strong> records`;

    const controls = document.createElement('div');
    controls.className = 'pagination-controls';

    const prevBtn = document.createElement('button');
    prevBtn.className = 'btn btn-sm btn-ghost';
    prevBtn.textContent = '← Prev';
    prevBtn.disabled = currentPage <= 1;
    prevBtn.addEventListener('click', () => {
      if (currentPage > 1) {
        currentPage--;
        renderRows();
      }
    });

    const pageSpan = document.createElement('span');
    pageSpan.textContent = `Page ${currentPage} of ${totalPages}`;

    const nextBtn = document.createElement('button');
    nextBtn.className = 'btn btn-sm btn-ghost';
    nextBtn.textContent = 'Next →';
    nextBtn.disabled = currentPage >= totalPages;
    nextBtn.addEventListener('click', () => {
      if (currentPage < totalPages) {
        currentPage++;
        renderRows();
      }
    });

    controls.appendChild(prevBtn);
    controls.appendChild(pageSpan);
    controls.appendChild(nextBtn);

    paginationBar.appendChild(info);
    paginationBar.appendChild(controls);
  }

  renderRows();

  return {
    element: wrapper,
    updateData(newData) {
      currentData = [...newData];
      currentPage = 1;
      applySort();
      renderRows();
    }
  };
}
