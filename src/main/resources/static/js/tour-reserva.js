(() => {
    const elemento = (nombre) => document.getElementById(`reserva-${nombre}`);
    const tarjeta = elemento('tour');
    if (!tarjeta) return;

    const botonFecha = elemento('boton-fecha');
    const botonIdioma = elemento('boton-idioma');
    const botonParticipantes = elemento('boton-participantes');
    const selectorHorarios = elemento('horarios');
    const botonComprar = elemento('comprar');
    const botonConfirmar = elemento('confirmar');
    const modalFecha = elemento('modal-fecha');
    const modalConfirmar = elemento('modal-confirmar');
    const fechasEnParalelo = window.matchMedia('(min-width: 768px)');
    const formatoFecha = new Intl.DateTimeFormat('es-PE', {
        dateStyle: 'medium', timeZone: 'UTC'
    });
    const formatoEntero = new Intl.NumberFormat('en-US');
    const limiteParticipantes = 20;
    let salidas = [];
    let fechasDisponibles = [];
    let participantes = 1;
    let fecha = '';
    let idioma = '';
    let salidaId = '';
    let salidaElegida;
    let revision;
    let confirmando = false;
    let calendario;

    function mostrarEstado(texto, color = 'secondary') {
        const estado = elemento('estado');
        estado.className = `small mt-2 mb-0 text-${color}`;
        estado.textContent = texto;
    }

    function importe(precio, cantidad = 1) {
        const centavos = centavosDe(precio) * BigInt(cantidad);
        return `USD ${formatoEntero.format(centavos / 100n)}.${String(centavos % 100n).padStart(2, '0')}`;
    }

    function textoFecha(valor) {
        return formatoFecha.format(new Date(`${valor}T00:00:00Z`));
    }

    function textoHora(valor) {
        return valor.endsWith(':00') && valor.length === 8 ? valor.slice(0, 5) : valor;
    }

    function sincronizarCalendario() {
        const cantidadDeMeses = fechasEnParalelo.matches ? 2 : 1;
        // Flatpickr mide el ancho de los meses: el modal debe estar visible.
        if (calendario?.config.showMonths !== cantidadDeMeses) {
            calendario?.destroy();
            calendario = flatpickr(elemento('fecha-elegida'), {
                appendTo: elemento('calendario'),
                inline: true,
                disableMobile: true,
                dateFormat: 'Y-m-d',
                ariaDateFormat: 'j F Y',
                locale: 'es',
                showMonths: cantidadDeMeses,
                onChange: (_fechas, valor) => {
                    fecha = valor;
                    actualizarSeleccion();
                    bootstrap.Modal.getOrCreateInstance(modalFecha).hide();
                }
            });
        }
        calendario.set('minDate', fechasDisponibles[0]);
        calendario.set('maxDate', fechasDisponibles.at(-1));
        calendario.set('enable', fechasDisponibles);
        calendario.setDate(fecha || [], false);
        calendario.jumpToDate(fecha || fechasDisponibles[0]);
    }

    modalFecha.addEventListener('shown.bs.modal', sincronizarCalendario);
    fechasEnParalelo.addEventListener('change', () => {
        if (modalFecha.classList.contains('show')) sincronizarCalendario();
    });

    function mostrarIdiomas(idiomas) {
        const opciones = idiomas.map((valor, indice) => {
            const etiqueta = document.createElement('label');
            etiqueta.className = 'dropdown-item rounded-3 d-flex align-items-center gap-2 py-2';
            const opcion = document.createElement('input');
            opcion.className = 'form-check-input m-0';
            opcion.type = 'radio';
            opcion.name = 'reserva-idioma-opcion';
            opcion.id = `reserva-idioma-opcion-${indice}`;
            opcion.checked = valor === idioma;
            opcion.addEventListener('change', () => {
                idioma = valor;
                bootstrap.Dropdown.getOrCreateInstance(botonIdioma).hide();
                actualizarSeleccion();
                if (!botonIdioma.disabled) botonIdioma.focus();
            });
            etiqueta.append(opcion, document.createTextNode(valor));
            return etiqueta;
        });
        elemento('idiomas').replaceChildren(...opciones);
    }

    function mostrarHorarios(horarios) {
        const opciones = horarios.map((salida) => {
            const hora = textoHora(salida.hora);
            const repetida = horarios.some((otra) => otra.id !== salida.id && otra.hora === salida.hora);
            const etiqueta = repetida ? `${hora} · ${importe(salida.precio)} · ${salida.cupos} cupos` : hora;
            return new Option(etiqueta, String(salida.id));
        });
        selectorHorarios.replaceChildren(new Option('Selecciona un horario', ''), ...opciones);
        selectorHorarios.value = salidaId;
        selectorHorarios.disabled = !horarios.length;
    }

    function actualizarSeleccion(mensajeAutomatico = true) {
        const aptas = salidas.filter((salida) => salida.cupos >= participantes);
        fechasDisponibles = [...new Set(aptas.map((salida) => salida.fecha))];
        if (!fechasDisponibles.includes(fecha)) fecha = '';
        const salidasDelDia = aptas.filter((salida) => salida.fecha === fecha);
        const idiomas = [...new Set(salidasDelDia.map((salida) => salida.idioma))];
        if (!idiomas.includes(idioma)) idioma = idiomas.length === 1 ? idiomas[0] : '';
        const horarios = salidasDelDia.filter((salida) => salida.idioma === idioma);
        if (!horarios.some((salida) => String(salida.id) === salidaId)) {
            salidaId = horarios.length === 1 ? String(horarios[0].id) : '';
        }
        salidaElegida = horarios.find((salida) => String(salida.id) === salidaId);

        elemento('cantidad').value = participantes;
        elemento('etiqueta-participantes').textContent = `${participantes} ${participantes === 1 ? 'participante' : 'participantes'}`;
        elemento('menos').disabled = participantes === 1;
        elemento('mas').disabled = participantes === limiteParticipantes;
        botonParticipantes.disabled = !salidas.length;
        botonFecha.disabled = !fechasDisponibles.length;
        botonIdioma.disabled = idiomas.length < 2;
        elemento('fecha').textContent = fecha ? textoFecha(fecha) : 'Selecciona una fecha';
        elemento('idioma').textContent = idioma || 'Selecciona un idioma';
        mostrarIdiomas(idiomas);
        mostrarHorarios(horarios);

        let salidasParaPrecio = aptas;
        if (salidasDelDia.length) salidasParaPrecio = salidasDelDia;
        if (horarios.length) salidasParaPrecio = horarios;
        const referencia = salidaElegida || salidasParaPrecio.reduce((menor, salida) =>
            !menor || centavosDe(salida.precio) < centavosDe(menor.precio) ? salida : menor, null);
        elemento('precio').textContent = referencia ? `${salidaElegida ? '' : 'Desde '}${importe(referencia.precio)}` : '—';
        elemento('total').textContent = salidaElegida ? importe(salidaElegida.precio, participantes) : '—';
        elemento('cupos').textContent = salidaElegida ? `Cupos disponibles: ${salidaElegida.cupos}` : '';
        if (botonComprar) botonComprar.disabled = !salidaElegida || confirmando;

        if (mensajeAutomatico) {
            if (!salidas.length) mostrarEstado('No hay salidas disponibles para este tour.');
            else if (!fechasDisponibles.length) mostrarEstado('No hay salidas con cupos suficientes para este grupo.');
            else mostrarEstado('');
        }
    }

    function centavosDe(precio) {
        const [entero, decimales = ''] = precio.split('.');
        return BigInt(entero + decimales.padEnd(2, '0'));
    }

    async function cargarSalidas(conservarMensaje = false) {
        const reintentar = elemento('reintentar');
        reintentar.hidden = true;
        try {
            const respuesta = await fetch(tarjeta.dataset.salidas, { cache: 'no-store' });
            if (!respuesta.ok) {
                if (respuesta.status === 404) {
                    salidas = [];
                    actualizarSeleccion(false);
                    if (!conservarMensaje) mostrarEstado('Este tour no está disponible para reservar.');
                    return;
                }
                throw new Error();
            }
            salidas = await respuesta.json();
            actualizarSeleccion(!conservarMensaje);
        } catch {
            reintentar.hidden = false;
            if (!conservarMensaje) mostrarEstado('No pudimos actualizar la disponibilidad. Inténtalo de nuevo.', 'danger');
        }
    }

    elemento('reintentar').addEventListener('click', () => cargarSalidas());
    elemento('menos').addEventListener('click', () => {
        if (participantes > 1) participantes--;
        actualizarSeleccion();
    });
    elemento('mas').addEventListener('click', () => {
        if (participantes < limiteParticipantes) participantes++;
        actualizarSeleccion();
    });
    elemento('continuar').addEventListener('click', () => {
        bootstrap.Dropdown.getOrCreateInstance(botonParticipantes).hide();
        botonParticipantes.focus();
    });
    selectorHorarios.addEventListener('change', () => {
        salidaId = selectorHorarios.value;
        actualizarSeleccion();
    });

    botonComprar?.addEventListener('click', () => {
        if (!salidaElegida) return;
        revision = { salidaId: salidaElegida.id, participantes, precioVisto: salidaElegida.precio };
        elemento('resumen-tour').textContent = tarjeta.dataset.tour;
        elemento('resumen-fecha').textContent = `${textoFecha(fecha)}, ${textoHora(salidaElegida.hora)}`;
        elemento('resumen-idioma').textContent = idioma;
        elemento('resumen-cantidad').textContent = participantes;
        elemento('resumen-precio').textContent = importe(salidaElegida.precio);
        elemento('resumen-total').textContent = importe(salidaElegida.precio, participantes);
        bootstrap.Modal.getOrCreateInstance(modalConfirmar).show();
    });

    modalConfirmar?.addEventListener('hide.bs.modal', (evento) => {
        if (confirmando) evento.preventDefault();
    });
    modalConfirmar?.addEventListener('hidden.bs.modal', () => {
        if (!botonComprar.disabled) botonComprar.focus();
        else if (!botonFecha.disabled) botonFecha.focus();
        else if (!botonParticipantes.disabled) botonParticipantes.focus();
    });

    botonConfirmar?.addEventListener('click', async () => {
        if (!revision || confirmando) return;
        confirmando = true;
        botonConfirmar.disabled = true;
        botonConfirmar.textContent = 'Confirmando…';
        try {
            const respuesta = await fetch(tarjeta.dataset.confirmacion, {
                method: 'POST',
                redirect: 'manual',
                headers: { 'Content-Type': 'application/json', [modalConfirmar.dataset.csrfCabecera]: modalConfirmar.dataset.csrfToken },
                body: JSON.stringify(revision)
            });
            if (respuesta.type === 'opaqueredirect' || [401, 403].includes(respuesta.status)) {
                mostrarEstado('No se pudo confirmar. Comprueba que tu sesión de turista siga activa.', 'danger');
            } else if (respuesta.ok) {
                const resultado = await respuesta.json();
                mostrarEstado(resultado.existente
                    ? `Ya tienes una reserva confirmada para esta salida (#${resultado.reservaId}).`
                    : `¡Compra confirmada! Tu reserva es #${resultado.reservaId}.`, 'success');
                await cargarSalidas(true);
            } else if ([404, 409].includes(respuesta.status)) {
                const error = await respuesta.json();
                mostrarEstado(error.detail || 'La salida ya no está disponible. Revisa tu selección.', 'danger');
                await cargarSalidas(true);
            } else {
                mostrarEstado('No se pudo confirmar la compra. Revisa tu selección e inténtalo de nuevo.', 'danger');
            }
        } catch {
            mostrarEstado('No pudimos verificar el resultado. Puedes reintentar sin duplicar la reserva.', 'danger');
        } finally {
            confirmando = false;
            botonConfirmar.disabled = false;
            botonConfirmar.textContent = 'Confirmar compra';
            actualizarSeleccion(false);
            bootstrap.Modal.getOrCreateInstance(modalConfirmar).hide();
        }
    });

    cargarSalidas();
})();
