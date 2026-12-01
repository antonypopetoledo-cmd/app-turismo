const formulario = document.querySelector('#formulario-tour');
const editando = formulario.dataset.edicion === 'true';
const etapas = [...formulario.querySelectorAll('[data-etapa]')];
const indicadores = document.querySelectorAll('.proveedor-etapa');
const anterior = document.querySelector('#etapa-anterior');
const siguiente = document.querySelector('#etapa-siguiente');
const publicar = document.querySelector('#publicar-tour');
const estadoFormulario = document.querySelector('#estado-formulario');
const descripcion = document.querySelector('#descripcion-tour');
const contadorDescripcion = document.querySelector('#contador-descripcion');
const fechaInicial = document.querySelector('#fecha-inicial');
const fechaFinal = document.querySelector('#fecha-final');
const dias = [...document.querySelectorAll('#dias-disponibles input')];
const diasIso = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
let etapaActual = 0;
let ultimaEtapaVisitada = 0;
let publicando = false;

const crearDesde = id => document.getElementById(id).content.firstElementChild.cloneNode(true);

function crearCalendario(campo, opciones = {}) {
    const error = document.getElementById(`${campo.id}-error`);
    const etiqueta = campo.labels[0];
    const calendario = flatpickr(campo, {
        locale: 'es',
        disableMobile: true,
        altInput: true,
        dateFormat: 'Y-m-d',
        altFormat: 'd/m/Y',
        ariaDateFormat: 'j F Y',
        minDate: formulario.dataset.fechaMinima,
        maxDate: '9999-12-31',
        onChange: () => {
            estadoFormulario.hidden = true;
            revalidarEtapaActual();
        },
        ...opciones
    });
    const visible = calendario.altInput;
    visible.id = `${campo.id}-visible`;
    visible.setAttribute('aria-required', 'true');
    visible.setAttribute('aria-describedby', error.id);
    etiqueta.htmlFor = visible.id;
    calendario.calendarContainer.classList.add('proveedor-calendario');
    return { calendario, visible, error };
}

const calendarioInicial = editando ? null : crearCalendario(fechaInicial);
const calendarioFinal = editando ? null : crearCalendario(fechaFinal, {
    disable: [fecha => fechaInicial.value !== '' &&
        calendarioInicial.calendario.formatDate(fecha, 'Y-m-d') < fechaInicial.value],
    onOpen: (_fechas, _valor, instancia) => instancia.redraw()
});

function actualizarNavegacion() {
    indicadores.forEach((indicador, indice) => {
        indicador.disabled = indice > ultimaEtapaVisitada + 1;
        if (indice === etapaActual) indicador.setAttribute('aria-current', 'step');
        else indicador.removeAttribute('aria-current');
    });
}

function mostrarEtapa(indice) {
    calendarioInicial?.calendario.close();
    calendarioFinal?.calendario.close();
    etapaActual = indice;
    ultimaEtapaVisitada = Math.max(ultimaEtapaVisitada, indice);
    etapas.forEach((etapa, posicion) => {
        etapa.hidden = posicion !== indice;
    });
    actualizarNavegacion();
    anterior.disabled = indice === 0;
    const ultima = indice === etapas.length - 1;
    siguiente.hidden = ultima;
    publicar.hidden = !ultima;
    estadoFormulario.hidden = true;
    etapas[indice].querySelector('h2').focus();
}

function validarTexto(campo) {
    if (campo.required && campo.matches('input[type="text"], input:not([type]), textarea')) {
        campo.setCustomValidity(campo.value && !campo.value.trim() ? 'Escribe un valor que no esté en blanco.' : '');
    }
}

function mostrarErrorFecha({ visible, error }, mensaje) {
    visible.classList.toggle('is-invalid', Boolean(mensaje));
    if (mensaje) visible.setAttribute('aria-invalid', 'true');
    else visible.removeAttribute('aria-invalid');
    error.textContent = mensaje;
}

function actualizarDisponibilidad() {
    if (editando) return;
    if (fechaInicial.closest('[data-etapa]').classList.contains('was-validated')) {
        mostrarErrorFecha(calendarioInicial, fechaInicial.value ? '' : 'Selecciona la fecha inicial.');
        let errorFinal = '';
        if (!fechaFinal.value) errorFinal = 'Selecciona la fecha final.';
        else if (fechaInicial.value && fechaFinal.value < fechaInicial.value) {
            errorFinal = 'La fecha final debe ser igual o posterior a la inicial.';
        } else if (fechaInicial.value && Date.parse(fechaFinal.value) - Date.parse(fechaInicial.value) >= 366 * 86400000) {
            errorFinal = 'El rango admite un máximo de 366 días inclusive.';
        }
        mostrarErrorFecha(calendarioFinal, errorFinal);
    }
    dias[0].setCustomValidity(dias.some(dia => dia.checked) ? '' : 'Selecciona al menos un día disponible.');
}

function validarEtapa(indice) {
    const etapa = etapas[indice];
    etapa.classList.add('was-validated');
    actualizarDisponibilidad();
    etapa.querySelectorAll('input, select, textarea').forEach(validarTexto);
    if (etapa.contains(encuentro.campo)) {
        validarVerificacion(encuentro);
        validarVerificacion(finalizacion);
    }

    for (const grupo of etapa.querySelectorAll('[data-grupo]')) {
        grupo.querySelector('[data-grupo-vacio]').hidden = !!grupo.querySelector('input');
    }
    const error = etapa.querySelector(':is(input, select, textarea):invalid, input[aria-invalid="true"], [data-grupo-vacio]:not([hidden])');
    const indicador = indicadores[indice];
    indicador.classList.toggle('proveedor-etapa--completada', !error);
    indicador.querySelector('[data-numero]').hidden = !error;
    indicador.querySelector('[data-check]').hidden = Boolean(error);
    indicador.querySelector('[data-completada]').hidden = Boolean(error);
    return error;
}

function revalidarEtapaActual() {
    if (etapas[etapaActual].classList.contains('was-validated')) validarEtapa(etapaActual);
}

function mostrarError(error) {
    if (error.matches('[data-grupo-vacio]')) error.nextElementSibling.focus();
    else if (error.matches('[aria-invalid="true"]')) error.focus();
    else error.reportValidity();
}

function validarHasta(limiteExclusivo) {
    for (let indice = 0; indice < limiteExclusivo; indice++) {
        const error = validarEtapa(indice);
        if (error) {
            if (indice !== etapaActual) mostrarEtapa(indice);
            mostrarError(error);
            return false;
        }
    }
    return true;
}

indicadores.forEach((indicador, indice) => {
    indicador.addEventListener('click', () => {
        if (indice === etapaActual) return;
        if (indice <= ultimaEtapaVisitada || validarHasta(indice)) mostrarEtapa(indice);
    });
});
siguiente.addEventListener('click', () => {
    const destino = etapaActual + 1;
    if (destino > ultimaEtapaVisitada) {
        if (validarHasta(destino)) mostrarEtapa(destino);
    } else {
        const error = validarEtapa(etapaActual);
        if (error) mostrarError(error);
        else mostrarEtapa(destino);
    }
});
anterior.addEventListener('click', () => mostrarEtapa(etapaActual - 1));
formulario.addEventListener('submit', enviarPublicacion);
formulario.addEventListener('input', () => {
    estadoFormulario.hidden = true;
    revalidarEtapaActual();
});

function actualizarContador() {
    contadorDescripcion.textContent = `${descripcion.value.length} / ${descripcion.maxLength}`;
}
descripcion.addEventListener('input', actualizarContador);
actualizarContador();

for (const grupo of formulario.querySelectorAll('[data-grupo]')) {
    const elementos = grupo.querySelector('[data-elementos]');
    const agregar = grupo.querySelector('[data-agregar-elemento]');
    const titulo = grupo.querySelector('legend').textContent;

    function agregarElemento(valor = '') {
        if (elementos.childElementCount >= 50) return;
        const elemento = crearDesde('plantilla-elemento');
        const campo = elemento.querySelector('input');
        campo.value = valor;
        campo.setAttribute('aria-label', `Elemento de ${titulo.toLowerCase()}`);
        elemento.querySelector('[data-eliminar]').addEventListener('click', () => {
            elemento.remove();
            agregar.disabled = false;
            revalidarEtapaActual();
            agregar.focus();
        });
        elementos.append(elemento);
        agregar.disabled = elementos.childElementCount >= 50;
        revalidarEtapaActual();
        return campo;
    }

    const guardados = grupo.querySelector('[data-elementos-guardados]')?.content.children;
    if (guardados?.length) [...guardados].forEach(elemento => agregarElemento(elemento.textContent));
    else agregarElemento();
    agregar.addEventListener('click', () => agregarElemento()?.focus());
}

const mismoPunto = document.querySelector('#mismo-punto');
const encuentro = crearVerificador('bloque-direccion-encuentro');
const finalizacion = crearVerificador('bloque-direccion-final');

function crearVerificador(id) {
    const bloque = document.getElementById(id);
    const campo = bloque.querySelector('input');
    const punto = {
        bloque,
        campo,
        direccionGuardada: editando ? campo.defaultValue.trim() : null,
        boton: bloque.querySelector('[data-verificar]'),
        estado: bloque.querySelector('[role="status"]'),
        opciones: bloque.querySelector('[data-coincidencias]'),
        selector: bloque.querySelector('select'),
        consulta: null,
        verificado: null
    };
    punto.campo.addEventListener('input', () => reiniciarVerificacion(punto));
    punto.boton.addEventListener('click', () => verificarDireccion(punto));
    return punto;
}

function reiniciarVerificacion(punto) {
    punto.consulta?.abort();
    punto.consulta = null;
    punto.verificado = null;
    punto.boton.disabled = punto.campo.disabled;
    punto.estado.textContent = conservarDireccion(punto) && !punto.campo.disabled ? 'Se conservará la dirección registrada.' : '';
    punto.opciones.hidden = true;
    punto.selector.replaceChildren();
    punto.selector.onchange = null;
    punto.campo.setCustomValidity('');
}

function obtenerVerificado(punto) {
    const direccion = punto.campo.value.trim();
    if (punto.verificado?.direccion === direccion) return punto.verificado;
    return conservarDireccion(punto) ? { direccion, referencia: null } : null;
}

function conservarDireccion(punto) {
    return punto.direccionGuardada && punto.campo.value.trim() === punto.direccionGuardada;
}

function validarVerificacion(punto) {
    if (punto.campo.disabled || !punto.campo.validity.valid || obtenerVerificado(punto)) return;
    const mensaje = punto.consulta ? 'Espera a que termine la verificación.' :
        punto.opciones.hidden ? 'Pulsa Verificar dirección.' : 'Selecciona una coincidencia.';
    punto.campo.setCustomValidity(mensaje);
}

function elegirCoincidencia(punto, direccion, coincidencia) {
    punto.verificado = coincidencia ? {
        direccion,
        referencia: coincidencia.referencia
    } : null;
    punto.estado.textContent = coincidencia ? `Dirección verificada: ${coincidencia.direccion}` :
        'Hay varias coincidencias. Selecciona una o escribe una dirección más precisa.';
    revalidarEtapaActual();
}

async function verificarDireccion(punto) {
    validarTexto(punto.campo);
    if (!punto.campo.reportValidity() || obtenerVerificado(punto) || punto.consulta) return;

    reiniciarVerificacion(punto);
    const direccion = punto.campo.value.trim();
    const consulta = new AbortController();
    punto.consulta = consulta;
    punto.boton.disabled = true;
    punto.estado.textContent = 'Verificando dirección…';
    revalidarEtapaActual();
    try {
        const respuesta = await fetch(formulario.dataset.urlGeocodificacion, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [formulario.dataset.csrfHeader]: formulario.dataset.csrfToken
            },
            body: JSON.stringify({ direccion }),
            signal: consulta.signal
        });
        if (punto.consulta !== consulta) return;
        if (respuesta.status === 429) {
            punto.estado.textContent = 'El servicio tiene un límite de consultas. Espera un momento y vuelve a verificar.';
            return;
        }
        if (respuesta.redirected || [401, 403].includes(respuesta.status)) {
            punto.estado.textContent = 'La sesión ya no permite verificar direcciones. Vuelve a iniciar sesión.';
            return;
        }
        if (!respuesta.ok) throw new Error('No se pudo geocodificar');
        const coincidencias = await respuesta.json();
        if (punto.consulta !== consulta || punto.campo.value.trim() !== direccion) return;

        if (coincidencias.length === 0) {
            punto.estado.textContent = 'No se encontró la dirección. Añade el número, distrito o ciudad e inténtalo de nuevo.';
        } else if (coincidencias.length === 1) {
            elegirCoincidencia(punto, direccion, coincidencias[0]);
        } else {
            punto.selector.replaceChildren(new Option('Selecciona una dirección', ''));
            coincidencias.forEach((coincidencia, indice) => {
                punto.selector.add(new Option(coincidencia.direccion, String(indice)));
            });
            punto.selector.onchange = () => elegirCoincidencia(punto, direccion, coincidencias[punto.selector.value]);
            punto.opciones.hidden = false;
            elegirCoincidencia(punto, direccion, null);
        }
    } catch {
        if (punto.consulta === consulta) {
            punto.estado.textContent = 'No se pudo contactar con el servicio de direcciones. Inténtalo de nuevo más tarde.';
        }
    } finally {
        if (punto.consulta === consulta) {
            punto.consulta = null;
            punto.boton.disabled = false;
            revalidarEtapaActual();
        }
    }
}

function actualizarDireccionFinal() {
    finalizacion.bloque.hidden = mismoPunto.checked;
    finalizacion.campo.disabled = mismoPunto.checked;
    reiniciarVerificacion(finalizacion);
    revalidarEtapaActual();
}
mismoPunto.addEventListener('change', actualizarDireccionFinal);
actualizarDireccionFinal();

const maximoParadas = 21;

function actualizarOrden(lista) {
    [...lista.children].forEach((tarjeta, indice) => {
        const posicion = tarjeta.querySelector('[data-posicion]');
        if (posicion) posicion.textContent = `Parada ${indice + 1}`;
        tarjeta.querySelector('[data-mover="anterior"]').disabled = indice === 0;
        tarjeta.querySelector('[data-mover="siguiente"]').disabled = indice === lista.childElementCount - 1;
    });
}

function agregarControles(tarjeta, lista, eliminarTarjeta) {
    const controles = crearDesde('plantilla-orden');
    const eliminar = controles.querySelector('[data-eliminar]');
    eliminar.addEventListener('click', eliminarTarjeta);
    controles.querySelectorAll('[data-mover]').forEach(boton => {
        boton.addEventListener('click', () => {
            const antes = boton.dataset.mover === 'anterior';
            const vecina = antes ? tarjeta.previousElementSibling : tarjeta.nextElementSibling;
            if (!vecina) return;
            if (antes) vecina.before(tarjeta);
            else vecina.after(tarjeta);
            actualizarOrden(lista);
            (boton.disabled ? eliminar : boton).focus();
        });
    });
    tarjeta.querySelector('[data-controles]').append(controles);
}

const paradas = document.querySelector('#paradas');
const agregarParada = document.querySelector('#agregar-parada');

function actualizarParadas() {
    actualizarOrden(paradas);
    agregarParada.disabled = paradas.childElementCount >= maximoParadas;
    revalidarEtapaActual();
}

agregarParada.addEventListener('click', () => {
    if (paradas.childElementCount >= maximoParadas) return;
    crearParada().querySelector('input').focus();
});

function crearParada(nombre = '', id) {
    const parada = crearDesde('plantilla-parada');
    if (id) parada.dataset.id = id;
    parada.querySelector('input').value = nombre;
    agregarControles(parada, paradas, () => {
        parada.remove();
        actualizarParadas();
        agregarParada.focus();
    });
    paradas.append(parada);
    actualizarParadas();
    return parada;
}

const zonaFotos = document.querySelector('#zona-fotos');
const seleccionarFotos = document.querySelector('#seleccionar-fotos');
const galeria = document.querySelector('#galeria-fotos');
const estadoFotos = document.querySelector('#estado-fotos');
const formatosFotos = new Set(seleccionarFotos.accept.split(','));
const maximoFotos = 5;
const maximoBytesFoto = 2 * 1024 * 1024;
const archivosPorTarjeta = new WeakMap();

function crearTarjetaFoto({ archivo, id, nombre, url, esPortada }) {
    const foto = crearDesde('plantilla-foto');
    if (archivo) archivosPorTarjeta.set(foto, archivo);
    if (id) foto.dataset.id = id;
    const imagen = foto.querySelector('img');
    const etiqueta = foto.querySelector('[data-nombre-foto]');
    etiqueta.textContent = nombre;
    etiqueta.title = nombre;
    const portada = foto.querySelector('input');
    portada.setAttribute('aria-label', `Usar ${nombre} como portada`);

    function quitarFoto() {
        const eraPortada = portada.checked;
        if (archivo) URL.revokeObjectURL(url);
        foto.remove();
        if (eraPortada && galeria.firstElementChild) {
            galeria.firstElementChild.querySelector('input').checked = true;
        }
        actualizarOrden(galeria);
    }

    agregarControles(foto, galeria, () => {
        quitarFoto();
        estadoFotos.textContent = '';
        seleccionarFotos.focus();
    });
    imagen.addEventListener('error', () => {
        if (!foto.isConnected) return;
        if (archivo) quitarFoto();
        else imagen.alt = 'Vista previa no disponible';
        estadoFotos.textContent = `No se pudo previsualizar ${nombre}.`;
    });
    imagen.src = url;
    galeria.append(foto);
    if (esPortada || galeria.childElementCount === 1) portada.checked = true;
}

function agregarFotos(archivos) {
    const avisos = new Set();
    for (const archivo of archivos) {
        if (!formatosFotos.has(archivo.type) || archivo.size === 0) {
            avisos.add('Solo se admiten imágenes JPG o PNG no vacías.');
        } else if (archivo.size > maximoBytesFoto) {
            avisos.add('Cada fotografía puede pesar como máximo 2 MB.');
        } else if (archivo.name.length > 255) {
            avisos.add('El nombre de la imagen no debe superar los 255 caracteres.');
        } else if (galeria.childElementCount >= maximoFotos) {
            avisos.add(`Puedes seleccionar como máximo ${maximoFotos} imágenes.`);
        } else {
            crearTarjetaFoto({ archivo, nombre: archivo.name, url: URL.createObjectURL(archivo) });
        }
    }
    actualizarOrden(galeria);
    estadoFotos.textContent = [...avisos].join(' ');
}

seleccionarFotos.addEventListener('change', () => {
    agregarFotos(seleccionarFotos.files);
    seleccionarFotos.value = '';
});
zonaFotos.addEventListener('dragover', evento => evento.preventDefault());
zonaFotos.addEventListener('drop', evento => {
    evento.preventDefault();
    agregarFotos(evento.dataTransfer.files);
});

const camposPublicacion = {
    titulo: ['titulo-tour', 'Título'], descripcion: ['descripcion-tour', 'Descripción'],
    ubicacionId: ['ubicacion-tour', 'Ubicación'], duracionHoras: ['duracion-tour', 'Duración'],
    encuentro: ['direccion-encuentro', 'Punto de encuentro'], finalizacion: ['direccion-final', 'Punto de finalización'],
    paradas: ['paradas', 'Paradas'], fotos: ['galeria-fotos', 'Fotografías'], indicePortada: ['galeria-fotos', 'Portada'],
    fechaInicial: ['fecha-inicial-visible', 'Fecha inicial'], fechaFinal: ['fecha-final-visible', 'Fecha final'],
    dias: ['dias-disponibles', 'Días disponibles'], hora: ['hora-salida', 'Hora de salida'],
    idioma: ['idioma-salida', 'Idioma'], cupos: ['cupos-salida', 'Cupos'], precio: ['precio-persona', 'Precio']
};
const gruposPublicacion = [...formulario.querySelectorAll('[data-grupo]')];

function crearCarga() {
    const valor = id => document.getElementById(id).value.trim();
    const fotos = [...galeria.children];
    const datos = {
        titulo: valor('titulo-tour'), descripcion: descripcion.value.trim(),
        ubicacionId: valor('ubicacion-tour'), duracionHoras: Number(valor('duracion-tour')),
        encuentro: obtenerVerificado(encuentro), mismoPunto: mismoPunto.checked,
        finalizacion: mismoPunto.checked ? null : obtenerVerificado(finalizacion),
        paradas: [...paradas.querySelectorAll('input')].map(campo => campo.value.trim()),
        indicePortada: fotos.length ? fotos.findIndex(foto => foto.querySelector('input').checked) : null
    };
    if (!editando) Object.assign(datos, {
        fechaInicial: fechaInicial.value, fechaFinal: fechaFinal.value,
        dias: dias.filter(dia => dia.checked).map(dia => diasIso[Number(dia.value) - 1]),
        hora: valor('hora-salida'), idioma: valor('idioma-salida'), cupos: Number(valor('cupos-salida')),
        precio: valor('precio-persona')
    });
    if (editando) {
        const precio = document.getElementById('precio-persona');
        if (!precio.readOnly && precio.value !== precio.defaultValue) datos.precio = precio.value;
    }
    for (const grupo of gruposPublicacion) {
        datos[grupo.dataset.campo] = [...grupo.querySelectorAll('input')].map(campo => campo.value.trim());
    }
    const carga = new FormData();
    carga.append('tour', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
    if (editando) {
        const cambios = {
            paradas: [...paradas.children].map(parada => parada.dataset.id ?? null),
            fotos: fotos.map(foto => foto.dataset.id ?? null)
        };
        carga.append('cambios', new Blob([JSON.stringify(cambios)], { type: 'application/json' }));
    }
    for (const foto of fotos) {
        const archivo = archivosPorTarjeta.get(foto);
        if (archivo) carga.append('fotos', archivo);
    }
    return carga;
}

function mostrarErroresPublicacion(errores) {
    const lista = document.createElement('ul');
    lista.className = 'mb-0 ps-3';
    let primeraEtapa = etapas.length;
    for (const { campo, mensaje } of errores) {
        const clave = campo.split(/[.\[]/)[0];
        if (campo === 'encuentro') reiniciarVerificacion(encuentro);
        if (campo === 'finalizacion') reiniciarVerificacion(finalizacion);
        const [id, etiqueta] = camposPublicacion[clave] ?? [];
        const grupo = gruposPublicacion.find(elemento => elemento.dataset.campo === clave);
        const seccion = (document.getElementById(id) ?? grupo)?.closest('[data-etapa]');
        if (seccion) primeraEtapa = Math.min(primeraEtapa, etapas.indexOf(seccion));
        const nombre = etiqueta ?? grupo?.querySelector('legend').textContent;
        const linea = document.createElement('li');
        linea.textContent = nombre ? `${nombre}: ${mensaje}` : mensaje;
        lista.append(linea);
    }
    if (primeraEtapa < etapas.length) mostrarEtapa(primeraEtapa);
    estadoFormulario.replaceChildren(lista);
    estadoFormulario.classList.add('text-danger');
    estadoFormulario.hidden = false;
    estadoFormulario.focus();
}

async function enviarPublicacion(evento) {
    evento.preventDefault();
    if (publicando || evento.submitter !== publicar || !validarHasta(etapas.length)) return;
    publicando = true;
    publicar.disabled = true;
    estadoFormulario.classList.remove('text-danger');
    estadoFormulario.hidden = false;
    estadoFormulario.textContent = editando ? 'Guardando cambios…' : 'Publicando tour…';
    try {
        const respuesta = await fetch(formulario.action, {
            method: 'POST',
            headers: { [formulario.dataset.csrfHeader]: formulario.dataset.csrfToken },
            body: crearCarga()
        });
        const destino = respuesta.headers.get('Location');
        if (respuesta.ok && destino) {
            window.location.assign(destino);
            return;
        }
        if (respuesta.redirected || [401, 403].includes(respuesta.status)) {
            mostrarErroresPublicacion([{ campo: 'formulario', mensaje: 'La sesión ya no permite guardar. Inicia sesión de nuevo antes de reintentar.' }]);
            return;
        }
        const contenido = await respuesta.json().catch(() => null);
        if (respuesta.status === 404 && editando) {
            mostrarErroresPublicacion([{ campo: 'formulario', mensaje: 'El tour no está disponible para edición.' }]);
        } else if (contenido?.errores?.length) mostrarErroresPublicacion(contenido.errores);
        else if (respuesta.status === 413) {
            mostrarErroresPublicacion([{ campo: 'fotos', mensaje: 'Revisa que cada imagen pese como máximo 2 MB.' }]);
        } else throw new Error('No se pudo confirmar el guardado');
    } catch {
        mostrarErroresPublicacion([{ campo: 'formulario', mensaje: 'No se pudo confirmar el guardado. Revisa Mis tours antes de reintentar.' }]);
    } finally {
        publicando = false;
        publicar.disabled = false;
    }
}

if (editando) {
    reiniciarVerificacion(encuentro);
    for (const parada of document.getElementById('paradas-guardadas').content.children) {
        crearParada(parada.textContent, parada.dataset.id);
    }
    for (const foto of document.getElementById('fotos-guardadas').content.children) {
        crearTarjetaFoto({ id: foto.dataset.id, nombre: foto.textContent, url: foto.dataset.url,
            esPortada: foto.dataset.portada === 'true' });
    }
    actualizarOrden(galeria);
}
actualizarNavegacion();
formulario.hidden = false;
