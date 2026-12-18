const form = document.querySelector('#search');
form.querySelectorAll('select, input[type=checkbox], input[type=number]').forEach(
  input => input.addEventListener('change', () => form.requestSubmit())
);
document.querySelectorAll('.card').forEach(button => {
  const dialog = document.getElementById(button.dataset.target);
  button.addEventListener('click', () => dialog.showModal());
  dialog.querySelector('.close').addEventListener('click', () => dialog.close());
  dialog.addEventListener('click', event => {
    if (event.target === dialog) {
      const r = dialog.getBoundingClientRect();
      if (event.clientX < r.left || event.clientX > r.right ||
          event.clientY < r.top || event.clientY > r.bottom) dialog.close();
    }
  });
});
