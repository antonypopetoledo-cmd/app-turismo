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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class MisToursPostgresTests {
    private static final String RUTA = "/turista/mis-tours";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;

    private final LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Lima"));
    private final String correo = UUID.randomUUID() + "@ejemplo.test";
    private final String otroCorreo = UUID.randomUUID() + "@ejemplo.test";
    private Long turista;
    private Long otroTurista;

    @BeforeEach
    void crearTuristas() {
        turista = crearTurista(correo);
        otroTurista = crearTurista(otroCorreo);
    }

    @Test
    void listaSoloLasReservasDelTuristaEnOrdenConPortadaYDetalle() throws Exception {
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

    private Long crearTurista(String email) {
        Long usuario = jdbc.queryForObject("""
                insert into users (firstname, lastname, email, password, role, is_active, creation_date)
                values ('Turista', 'Prueba', ?, 'sin-ingreso', 'TURISTA', true, ?) returning id
                """, Long.class, email, ahora.toLocalDate());
        return jdbc.queryForObject("insert into tourists (user_id) values (?) returning id", Long.class, usuario);
    }

    private Long reservar(Long idTurista, String nombre, int dias, String estado, boolean visible, int latitud) {
        Long tour = jdbc.queryForObject("""
                insert into tours (supplier_id, location_id, title, description, meeting_point_address,
                    meeting_point_latitud, meeting_point_longitud, finish_point_address, finish_point_latitud,
                    finish_point_longitud, approval_state, is_visible, creation_date, total_price, duration_hours)
                values ((select min(id) from suppliers), (select min(id) from locations), ?, 'Tour de prueba',
                    'Puerta del museo', ?, -77, 'Lima', -12, -77, 'APROBADO', ?, ?, 99, 2) returning id
                """, Long.class, nombre, latitud, visible, ahora.toLocalDate());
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
