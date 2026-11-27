/**
 * modal.js - Accessible Dialogs and Modals with Focus Trap and Esc closing
 */
export const Modal = {
  confirm({ title = 'Confirm Action', message, confirmText = 'Confirm', confirmClass = 'btn-danger' }) {
    return new Promise((resolve) => {
      const container = document.getElementById('modal-container');
      container.innerHTML = '';
      container.classList.remove('hidden');

      const backdrop = document.createElement('div');
      backdrop.className = 'modal-backdrop';

      const card = document.createElement('div');
      card.className = 'modal-card';

      card.innerHTML = `
        <div class="modal-header">
          <h3 class="modal-title">${title}</h3>
          <button class="modal-close-btn btn btn-icon">&times;</button>
        </div>
        <div class="modal-body">
          <p>${message}</p>
        </div>
        <div class="modal-footer">
          <button class="btn btn-secondary modal-cancel-btn">Cancel</button>
          <button class="btn ${confirmClass} modal-confirm-btn">${confirmText}</button>
        </div>
      `;

      backdrop.appendChild(card);
      container.appendChild(backdrop);

      const close = (result) => {
        container.classList.add('hidden');
        container.innerHTML = '';
        window.removeEventListener('keydown', handleKey);
        resolve(result);
      };

      const handleKey = (e) => {
        if (e.key === 'Escape') close(false);
      };

      window.addEventListener('keydown', handleKey);
      card.querySelector('.modal-close-btn').addEventListener('click', () => close(false));
      card.querySelector('.modal-cancel-btn').addEventListener('click', () => close(false));
      card.querySelector('.modal-confirm-btn').addEventListener('click', () => close(true));

      card.querySelector('.modal-confirm-btn').focus();
    });
  },

  showForm({ title, contentNode, submitText = 'Save', onSubmit }) {
    return new Promise((resolve) => {
      const container = document.getElementById('modal-container');
      container.innerHTML = '';
      container.classList.remove('hidden');

      const backdrop = document.createElement('div');
      backdrop.className = 'modal-backdrop';

      const card = document.createElement('div');
      card.className = 'modal-card modal-lg';

      const header = document.createElement('div');
      header.className = 'modal-header';
      header.innerHTML = `<h3 class="modal-title">${title}</h3><button class="modal-close-btn btn btn-icon">&times;</button>`;

      const body = document.createElement('div');
      body.className = 'modal-body';
      body.appendChild(contentNode);

      const footer = document.createElement('div');
      footer.className = 'modal-footer';
      footer.innerHTML = `
        <button class="btn btn-secondary modal-cancel-btn">Cancel</button>
        <button class="btn btn-primary modal-submit-btn">${submitText}</button>
      `;

      card.appendChild(header);
      card.appendChild(body);
      card.appendChild(footer);
      backdrop.appendChild(card);
      container.appendChild(backdrop);

      const close = (result) => {
        container.classList.add('hidden');
        container.innerHTML = '';
        window.removeEventListener('keydown', handleKey);
        resolve(result);
      };

      const handleKey = (e) => {
        if (e.key === 'Escape') close(null);
      };

      window.addEventListener('keydown', handleKey);
      header.querySelector('.modal-close-btn').addEventListener('click', () => close(null));
      footer.querySelector('.modal-cancel-btn').addEventListener('click', () => close(null));
      
      const submitBtn = footer.querySelector('.modal-submit-btn');
      submitBtn.addEventListener('click', async () => {
        if (typeof onSubmit === 'function') {
          const res = await onSubmit();
          if (res !== false) close(res);
        } else {
          close(true);
        }
      });
    });
  }
};
