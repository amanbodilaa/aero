/**
 * export.js - CSV Download and Print-to-PDF export utilities
 */
export function exportToCSV(filename, headers, rows) {
  let csvContent = 'data:text/csv;charset=utf-8,';
  
  // Header row
  csvContent += headers.map(h => `"${String(h).replace(/"/g, '""')}"`).join(',') + '\r\n';

  // Data rows
  rows.forEach(row => {
    const rowData = row.map(cell => `"${String(cell || '').replace(/"/g, '""')}"`).join(',');
    csvContent += rowData + '\r\n';
  });

  const encodedUri = encodeURI(csvContent);
  const link = document.createElement('a');
  link.setAttribute('href', encodedUri);
  link.setAttribute('download', filename.endsWith('.csv') ? filename : filename + '.csv');
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
}

export function triggerPrint() {
  window.print();
}
