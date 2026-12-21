const qs = (s) => document.querySelector(s);

(function init () {
  bindEvents();

  // El clic en la fila lo resuelve el router global (data-path).
  // Aquí solo se agrega el teclado: Enter sobre una fila equivale a un clic.
  qs('.patrols-planned-table')?.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && e.target.matches('tr[data-path]')) e.target.click();
  });

})();