/**
 * form.js - Form rendering and error helper
 */
export function displayFormErrors(container, errors) {
  // Clear previous errors
  container.querySelectorAll('.field-error').forEach(el => el.remove());
  container.querySelectorAll('.is-invalid').forEach(el => el.classList.remove('is-invalid'));
  
  const existingSummary = container.querySelector('.form-error-summary');
  if (existingSummary) existingSummary.remove();

  if (!errors || Object.keys(errors).length === 0) return;

  // Add summary
  const summary = document.createElement('div');
  summary.className = 'form-error-summary';
  summary.textContent = 'Please correct the highlighted errors before proceeding.';
  container.prepend(summary);

  let firstField = null;

  for (const [field, message] of Object.entries(errors)) {
    const input = container.querySelector(`[name="${field}"]`);
    if (input) {
      input.classList.add('is-invalid');
      const errEl = document.createElement('span');
      errEl.className = 'field-error';
      errEl.textContent = message;
      input.parentNode.appendChild(errEl);

      if (!firstField) firstField = input;
    }
  }

  if (firstField) firstField.focus();
}

export function clearFormErrors(container) {
  container.querySelectorAll('.field-error').forEach(el => el.remove());
  container.querySelectorAll('.is-invalid').forEach(el => el.classList.remove('is-invalid'));
  const existingSummary = container.querySelector('.form-error-summary');
  if (existingSummary) existingSummary.remove();
}
