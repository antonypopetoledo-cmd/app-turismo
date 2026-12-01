document.addEventListener('DOMContentLoaded', () => {
    const campoBusqueda = document.querySelector('#buscar-tour');
    const filtroEstado = document.querySelector('#filtro-estado');
    const tarjetas = [...document.querySelectorAll('#lista-tours-proveedor [data-estado]')];
    const mensajeSinResultados = document.querySelector('#sin-resultados');

    if (!campoBusqueda || !filtroEstado || tarjetas.length === 0) {
        return;
    }

    const filtrarTours = () => {
        const texto = campoBusqueda.value.trim().toLocaleLowerCase();
        const estado = filtroEstado.value;
        let visibles = 0;

        tarjetas.forEach(tarjeta => {
            const coincideTexto = tarjeta.dataset.texto.includes(texto);
            const coincideEstado = !estado || tarjeta.dataset.estado === estado;
            const mostrar = coincideTexto && coincideEstado;

            tarjeta.hidden = !mostrar;
            visibles += mostrar ? 1 : 0;
        });

        mensajeSinResultados.hidden = visibles > 0;
    };

    campoBusqueda.addEventListener('input', filtrarTours);
    filtroEstado.addEventListener('change', filtrarTours);
});
