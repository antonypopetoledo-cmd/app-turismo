(() => {
    const tarjetas = [...document.querySelectorAll('.mis-tours-tarjeta')];
    const modal = document.querySelector('#mis-tours-reserva');
    const detalle = modal.querySelector('.modal-body');
    modal.addEventListener('show.bs.modal', (evento) => {
        const plantilla = evento.relatedTarget?.closest('.mis-tours-tarjeta')?.querySelector('.mis-tours-detalle');
        if (plantilla) detalle.replaceChildren(plantilla.content.cloneNode(true));
    });
    modal.addEventListener('hidden.bs.modal', () => detalle.replaceChildren());

    for (const imagen of document.querySelectorAll('.mis-tours-portada')) {
        const usarRespaldo = () => { imagen.src = imagen.dataset.respaldo; };
        if (imagen.complete && imagen.naturalWidth === 0) usarRespaldo();
        else imagen.addEventListener('error', usarRespaldo, { once: true });
    }

    const panel = document.querySelector('.mis-tours-panel-mapa');
    const aviso = panel.querySelector('.mis-tours-aviso-mapa');
    const contenedor = panel.querySelector('.mis-tours-mapa');
    const mensajeError = aviso.textContent;
    const ubicaciones = agruparUbicaciones(tarjetas);
    if (ubicaciones.size === 0) {
        aviso.textContent = tarjetas.length
            ? 'No hay puntos de encuentro disponibles para mostrar en esta pestaña.'
            : 'Aquí verás los puntos de encuentro de tus reservas.';
        return;
    }

    aviso.textContent = 'Cargando mapa…';
    let mapa;
    let mapaFallido = false;
    const temporizador = window.setTimeout(mostrarError, 10000);
    cargarLeaflet().then(() => {
        if (mapaFallido) return;
        const leaflet = window.L;
        panel.classList.add('mapa-iniciado');
        mapa = leaflet.map(contenedor, { scrollWheelZoom: false });
        const icono = leaflet.divIcon({ className: 'mis-tours-marcador', iconSize: [20, 20] });
        const limites = [];
        for (const { coordenadas, reservas } of ubicaciones.values()) {
            limites.push(coordenadas);
            const nombres = reservas.map(({ nombre }) => nombre);
            const marcador = leaflet.marker(coordenadas, { icon: icono, title: nombres.join(', ') })
                .bindPopup(crearContenidoMarcador(reservas)).addTo(mapa);
            for (const { tarjeta, boton } of reservas) {
                tarjeta.addEventListener('click', (evento) => {
                    if (mapaFallido || (evento.target.closest('button') && !boton.contains(evento.target))) return;
                    tarjetas.forEach((otra) => otra.classList.toggle('seleccionada', otra === tarjeta));
                    mapa.setView(coordenadas, Math.max(mapa.getZoom(), 13));
                    marcador.openPopup();
                    if (boton.contains(evento.target) && window.matchMedia('(max-width: 767.98px)').matches) {
                        panel.scrollIntoView({ block: 'nearest' });
                    }
                });
            }
        }

        mapa.fitBounds(limites, { padding: [32, 32], maxZoom: 15 });
        const teselas = leaflet.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        });
        teselas.once('tileload', () => {
            window.clearTimeout(temporizador);
            aviso.hidden = true;
            for (const { reservas } of ubicaciones.values()) {
                for (const { boton } of reservas) boton.hidden = false;
            }
        });
        teselas.once('load', () => { if (!aviso.hidden) mostrarError(); });
        teselas.addTo(mapa);
    }).catch(mostrarError);

    function mostrarError() {
        if (mapaFallido) return;
        mapaFallido = true;
        window.clearTimeout(temporizador);
        aviso.textContent = mensajeError;
        aviso.hidden = false;
        mapa?.remove();
        panel.classList.remove('mapa-iniciado');
    }

    function agruparUbicaciones(elementos) {
        const grupos = new Map();
        for (const tarjeta of elementos) {
            const { latitud, longitud } = tarjeta.dataset;
            if (!latitud?.trim() || !longitud?.trim()) continue;
            const coordenadas = [Number(latitud), Number(longitud)];
            if (!coordenadas.every(Number.isFinite)) continue;
            const clave = coordenadas.join(',');
            if (!grupos.has(clave)) grupos.set(clave, { coordenadas, reservas: [] });
            grupos.get(clave).reservas.push({
                tarjeta,
                boton: tarjeta.querySelector('.mis-tours-centrar'),
                nombre: tarjeta.querySelector('.mis-tours-nombre').textContent,
                fecha: tarjeta.querySelector('.mis-tours-fecha').textContent
            });
        }
        return grupos;
    }

    function crearContenidoMarcador(reservas) {
        const lista = document.createElement('ul');
        lista.className = 'list-unstyled mb-0';
        for (const { nombre, fecha } of reservas) {
            const fila = document.createElement('li');
            const titulo = document.createElement('strong');
            titulo.textContent = nombre;
            fila.append(titulo, document.createElement('br'), fecha);
            lista.append(fila);
        }
        return lista;
    }

    function cargarLeaflet() {
        const base = 'https://unpkg.com/leaflet@1.9.4/dist/';
        const estilos = document.createElement('link');
        estilos.rel = 'stylesheet';
        estilos.href = `${base}leaflet.css`;
        estilos.integrity = 'sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=';
        const script = document.createElement('script');
        script.src = `${base}leaflet.js`;
        script.integrity = 'sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=';
        return Promise.all([estilos, script].map((recurso) => new Promise((resolver, rechazar) => {
            recurso.crossOrigin = 'anonymous';
            recurso.addEventListener('load', resolver, { once: true });
            recurso.addEventListener('error', rechazar, { once: true });
            document.head.append(recurso);
        })));
    }
})();
