/* BANCO ANDINO · Mejoras visuales de la interfaz.
   La lógica, los permisos y el almacenamiento siguen en Java. */
document.addEventListener('DOMContentLoaded', () => {
  // Menú para teléfonos y tabletas
  const menu = document.querySelector('#sidebar');
  const shade = document.querySelector('#sidebarShade');
  const toggle = document.querySelector('#menuToggle');
  const cerrarMenu = () => { menu?.classList.remove('open'); shade?.classList.remove('show'); };
  toggle?.addEventListener('click', () => { menu?.classList.toggle('open'); shade?.classList.toggle('show'); });
  shade?.addEventListener('click', cerrarMenu);
  document.addEventListener('keydown', e => { if (e.key === 'Escape') cerrarMenu(); });

  // Mostrar / ocultar contraseña en acceso
  document.querySelectorAll('[data-password]').forEach(button => {
    button.addEventListener('click', () => {
      const field = document.getElementById(button.dataset.password);
      if (!field) return;
      field.type = field.type === 'password' ? 'text' : 'password';
      button.setAttribute('aria-label', field.type === 'password' ? 'Mostrar contraseña' : 'Ocultar contraseña');
      button.textContent = field.type === 'password' ? '◉' : '◌';
    });
  });

  // Buscador local: solo filtra filas visibles, no altera datos reales.
  const search = document.querySelector('#ticketSearch');
  const state = document.querySelector('#ticketStatus');
  const type = document.querySelector('#ticketType');
  const searchRows = document.querySelectorAll('.tickets-table tbody tr');
  const filter = () => {
    const query = (search?.value || '').trim().toLocaleLowerCase('es');
    let matches = 0;
    searchRows.forEach(row => {
      const ok = (row.dataset.search || '').includes(query) &&
        (!state?.value || row.dataset.status === state.value) &&
        (!type?.value || row.dataset.type === type.value);
      row.hidden = !ok;
      if (ok) matches++;
    });
    const empty = document.getElementById('noFilterResults');
    if (empty) empty.hidden = matches !== 0;
  };
  [search, state, type].forEach(control => control?.addEventListener('input', filter));

  // Formulario nuevo ticket: campos condicionales y desplegables en cascada.
  const ticketForm = document.getElementById('createTicketForm');
  if (ticketForm) {
    const incident = document.getElementById('incidenciaFields');
    const request = document.getElementById('requerimientoFields');
    const category = document.getElementById('categoriaInc');
    const subcategory = document.getElementById('subcatInc');
    const problem = document.getElementById('tipoInc');
    const service = document.getElementById('servicioSelect');
    const equipment = document.getElementById('equipoSelect');
    const options = [...problem.options].filter(option => option.dataset.cat);
    const questions = document.getElementById('empleadoQuestion');
    const result = document.getElementById('triageResult');

    const setType = () => {
      const isIncident = ticketForm.querySelector('[name=tipo_ticket]:checked')?.value === 'incidencia';
      incident.hidden = !isIncident;
      request.hidden = isIncident;
      category.required = subcategory.required = problem.required = equipment.required = isIncident;
      service.required = !isIncident;
      const clientQuestion = ticketForm.querySelector('[name=clientes][value=si]');
      if (clientQuestion) clientQuestion.required = isIncident;
      updateTriage();
    };
    const updateProblems = () => {
      const catId = category.value;
      const subValues = [...new Set(options.filter(option => option.dataset.cat === catId).map(option => option.dataset.sub))];
      const prior = subcategory.value;
      subcategory.innerHTML = '<option value="">Selecciona una subcategoría</option>';
      subValues.forEach(id => {
        const item = document.createElement('option');
        item.value = id;
        item.textContent = id === 'directo' ? 'General' : ({
          'G-HW-OF': 'Equipos de oficina',
          'G-HW-FIN': 'Equipos financieros',
          'G-SOFT-BCA': 'Sistema bancario',
          'G-SOFT-OF': 'Aplicaciones de oficina'
        }[id] || id);
        subcategory.appendChild(item);
      });
      subcategory.value = subValues.includes(prior) ? prior : '';
      filterProblems();
    };
    const filterProblems = () => {
      const catId = category.value;
      const sub = subcategory.value;
      problem.value = '';
      options.forEach(option => {
        const show = !!catId && !!sub && option.dataset.cat === catId && option.dataset.sub === sub;
        option.hidden = !show;
        option.disabled = !show;
      });
    };
    const updateTriage = () => {
      const a = ticketForm.querySelector('[name=clientes]:checked')?.value;
      const b = ticketForm.querySelector('[name=empleado]:checked')?.value;
      const showSecond = a === 'no';
      questions.hidden = !showSecond;
      questions.querySelectorAll('input').forEach(input => { input.required = showSecond && !incident.hidden && input.value === 'si'; });
      const label = a === 'si' ? 'Bloqueo total · nivel 3' : a === 'no' && b === 'si' ? 'Bloqueo parcial · nivel 2' : a === 'no' && b === 'no' ? 'Sin bloqueo · nivel 1' : 'Responde para conocer el nivel de bloqueo.';
      result.textContent = '◉ ' + label;
    };
    ticketForm.querySelectorAll('[name=tipo_ticket]').forEach(control => control.addEventListener('change', setType));
    ticketForm.querySelectorAll('[name=clientes], [name=empleado]').forEach(control => control.addEventListener('change', updateTriage));
    category.addEventListener('change', updateProblems);
    subcategory.addEventListener('change', filterProblems);
    setType();
    updateProblems();
  }
});
