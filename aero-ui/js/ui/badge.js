/**
 * badge.js - Universal Status Badge Renderer
 * User Stories: US-02, US-06, US-09, US-12, US-24
 */
export function createBadge(status) {
  const span = document.createElement('span');
  span.className = 'badge';
  span.textContent = status || '-';

  switch (status) {
    case 'Draft':
      span.classList.add('badge-draft');
      break;
    case 'Active':
    case 'Available':
      span.classList.add('badge-active');
      break;
    case 'Due for Return':
    case 'Pending':
    case 'Under Maintenance':
      span.classList.add('badge-due');
      break;
    case 'Overdue':
    case 'Cancelled':
      span.classList.add('badge-overdue');
      break;
    case 'Closed':
    case 'Retired':
    case 'Inactive':
      span.classList.add('badge-closed');
      break;
    case 'Leased':
    case 'Invoiced':
      span.classList.add('badge-leased');
      break;
    default:
      span.classList.add('badge-info');
      break;
  }

  return span;
}
