package com.example.demo.controllers;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import com.example.demo.pruebas.DatosPrueba;
import com.example.demo.pruebas.PruebaPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@PruebaPostgres
@Transactional
class MisToursPostgresTests {
    private static final String RUTA = "/turista/mis-tours";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DatosPrueba datos;

    private final LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Lima"));
    private final String correo = DatosPrueba.correoNuevo();
    private Long turista;
    private Long proveedor;
    private Long ubicacion;

    @BeforeEach
    void crearTuristas() {
        turista = datos.crearTurista(correo);
    }

    @Test
    void listaSoloLasReservasDelTuristaEnOrdenConPortadaYDetalle() throws Exception {
        String otroCorreo = DatosPrueba.correoNuevo();
        Long otroTurista = datos.crearTurista(otroCorreo);
        reservar(turista, "Próximo lejano", 3, "CONFIRMADA", true, -11);
        Long tourCercano = reservar(turista, "Próximo cercano", 1, "CONFIRMADA", true, -12);
        reservar(otroTurista, "Reserva privada del segundo turista", 2, "CONFIRMADA", true, -13);
        Long portada = crearPortada(tourCercano);

        String html = mvc.perform(get(RUTA).param("turistaId", otroTurista.toString()).with(user(correo).roles("TURISTA")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Reserva privada del segundo turista"))))
                .andExpect(content().string(containsString("/tours/fotos/" + portada)))
                .andExpect(content().string(containsString("Quechua de prueba")))
                .andExpect(content().string(containsString("S/ 45,50")))
                .andExpect(content().string(containsString("Puerta del museo")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        verificarOrden(html, "Próximo cercano", "Próximo lejano");

        mvc.perform(get(RUTA).with(user(otroCorreo).roles("TURISTA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reserva privada del segundo turista")))
                .andExpect(content().string(not(containsString("Próximo lejano"))));
    }

    @Test
    void muestraHistorialSinCambiarEstadosNiPublicarUbicacionesInutilizables() throws Exception {
        Long tourPasado = reservar(turista, "Confirmada pasada", -1, "CONFIRMADA", false, -11);
        Long portadaOculta = crearPortada(tourPasado);
        reservar(turista, "Cancelada futura", 1, "CANCELADA", true, -12);
        reservar(turista, "Finalizada anterior", -2, "FINALIZADA", true, 100);

        String html = mvc.perform(get(RUTA).param("pestana", "historial").with(user(correo).roles("TURISTA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-estado=\"CONFIRMADA\">Confirmada")))
                .andExpect(content().string(containsString("data-estado=\"CANCELADA\">Cancelada")))
                .andExpect(content().string(containsString("data-estado=\"FINALIZADA\">Finalizada")))
                .andExpect(content().string(containsString("/img/tour-default.jpg")))
                .andExpect(content().string(not(containsString("/tours/fotos/" + portadaOculta))))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        verificarOrden(html, "Cancelada futura", "Confirmada pasada", "Finalizada anterior");
        assertEquals(1, html.split("data-latitud=", -1).length - 1);
        assertEquals("CONFIRMADA", jdbc.queryForObject("""
                select b.booking_state from bookings b join tours_departures d on b.tour_departure_id = d.id
                where d.tour_id = ?
                """, String.class, tourPasado));

        mvc.perform(get(RUTA).with(user(correo).roles("TURISTA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tienes próximos tours")))
                .andExpect(content().string(not(containsString("Confirmada pasada"))));
    }

    @Test
    void exigeSesionYRolDeTurista() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        for (String rol : new String[]{"PROVEEDOR", "ADMIN"}) {
            mvc.perform(get(RUTA).with(user(correo).roles(rol))).andExpect(status().isForbidden());
        }
        mvc.perform(get(RUTA).with(user("sin-perfil@ejemplo.test").roles("TURISTA")))
                .andExpect(status().isForbidden());
        mvc.perform(get(RUTA).param("pestana", "historial").with(user(correo).roles("TURISTA")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Tu historial está vacío")));
    }

    private Long reservar(Long idTurista, String nombre, int dias, String estado, boolean visible, int latitud) {
        if (proveedor == null) {
            proveedor = datos.crearProveedor().id();
            ubicacion = datos.crearUbicacion();
        }
        Long tour = datos.crearTour(proveedor, ubicacion, nombre, visible, latitud);
        var salida = ahora.plusDays(dias);
        Long idSalida = jdbc.queryForObject("""
                insert into tours_departures (tour_id, date, start_time, language, departure_state, price, quotas)
                values (?, ?, ?, 'Quechua de prueba', 'DISPONIBLE', 99, 10) returning id
                """, Long.class, tour, salida.toLocalDate(), salida);
        jdbc.update("""
                insert into bookings (tourist_id, tour_departure_id, capacity, unit_price, total_price,
                    booking_state, booking_date) values (?, ?, 2, 22.75, 45.50, ?, ?)
                """, idTurista, idSalida, estado, ahora.minusDays(3));
        return tour;
    }

    private Long crearPortada(Long idTour) {
        return jdbc.queryForObject("""
                insert into tours_images (tour_id, name, display_order, is_portrait, image_data, content_type)
                values (?, 'portada.jpg', 1, true, decode('00', 'hex'), 'image/jpeg') returning id
                """, Long.class, idTour);
    }

    private void verificarOrden(String html, String... nombres) {
        int anterior = -1;
        for (String nombre : nombres) {
            int posicion = html.indexOf(nombre);
            assertTrue(posicion > anterior, () -> "No se encontró en el orden esperado: " + nombre);
            anterior = posicion;
        }
    }
}
