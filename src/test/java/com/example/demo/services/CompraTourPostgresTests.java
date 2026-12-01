package com.example.demo.services;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.demo.dtos.CompraTourDTO.Confirmacion;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class CompraTourPostgresTests {
    private static final LocalDate HOY = LocalDate.now(ZoneId.of("America/Lima"));
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CompraTourService compras;
    @Autowired private EntityManager entidades;
    @Autowired private TransactionTemplate transaccion;
    private String primerTurista;
    private String segundoTurista;
    private Long tour;
    private Long salida;

    @BeforeEach
    void crearDatos() {
        tour = jdbc.queryForObject("""
                insert into tours (supplier_id, location_id, title, description, meeting_point_address,
                    meeting_point_latitud, meeting_point_longitud, finish_point_address,
                    finish_point_latitud, finish_point_longitud, approval_state, is_visible, creation_date,
                    total_price, duration_hours)
                values ((select min(id) from suppliers), (select min(id) from locations),
                    ?, 'Tour de prueba', 'Lima', -12, -77, 'Lima', -12, -77, 'APROBADO', true, ?, 99, 2)
                returning id
                """, Long.class, "Reserva de prueba " + UUID.randomUUID(), HOY);
        salida = crearSalida(HOY.plusDays(1), "DISPONIBLE", 2);
        primerTurista = crearTurista();
        segundoTurista = crearTurista();
    }

    @AfterEach
    void borrarDatosDePrueba() {
        if (tour != null) {
            jdbc.update("delete from bookings where tour_departure_id in (select id from tours_departures where tour_id = ?)", tour);
            jdbc.update("delete from tours_departures where tour_id = ?", tour);
            jdbc.update("delete from tours where id = ?", tour);
        }
        for (String correo : new String[]{primerTurista, segundoTurista}) {
            if (correo == null) continue;
            jdbc.update("delete from tourists where user_id = (select id from users where email = ?)", correo);
            jdbc.update("delete from users where email = ?", correo);
        }
    }

    @Test
    void consultaSalidasRealesYRenderizaLaTarjetaSegunElRol() throws Exception {
        crearSalida(HOY, "DISPONIBLE", 2);
        crearSalida(HOY.plusDays(2), "BLOQUEADO", 2);
        crearSalida(HOY.plusDays(3), "DISPONIBLE", 0);
        mvc.perform(get("/tours/{id}/salidas", tour))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fecha").value(HOY.plusDays(1).toString()))
                .andExpect(jsonPath("$[0].hora").value("09:30:00"))
                .andExpect(jsonPath("$[0].idioma").value("Español"))
                .andExpect(jsonPath("$[0].precio").value("17.25"))
                .andExpect(jsonPath("$[0].cupos").value(2));
        mvc.perform(get("/tours/{id}", tour)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Inicia sesión para comprar")))
                .andExpect(content().string(not(containsString("id=\"reserva-confirmar\""))));
        mvc.perform(get("/tours/{id}", tour).with(user(primerTurista).roles("TURISTA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"reserva-confirmar\"")))
                .andExpect(content().string(containsString("data-csrf-token=\"")))
                .andExpect(content().string(containsString("/tours/" + tour + "/salidas")));
        assertEquals(0, cantidadReservas());
    }

    @Test
    void soloUnTuristaConCsrfPuedeConfirmarPorElPrecioVigente() throws Exception {
        mvc.perform(confirmacion(2, "17.25").with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(confirmacion(2, "17.25").with(user(primerTurista).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(confirmacion(2, "17.25").with(user(primerTurista).roles("TURISTA")))
                .andExpect(status().isForbidden());
        mvc.perform(confirmacion(0, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(confirmacion(2, "99").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(containsString("Cambió el precio")));
        assertEquals(0, cantidadReservas());
        assertEquals(2, cuposRestantes());

        mvc.perform(confirmacion(2, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.existente").value(false));
        mvc.perform(confirmacion(2, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.existente").value(true));
        assertEquals(1, cantidadReservas());
        assertEquals(0, cuposRestantes());
        assertEquals("AGOTADO", jdbc.queryForObject("select departure_state from tours_departures where id = ?", String.class, salida));
        assertEquals("CONFIRMADA", jdbc.queryForObject("select booking_state from bookings where tour_departure_id = ?", String.class, salida));
        assertEquals(0, new BigDecimal("34.50").compareTo(jdbc.queryForObject(
                "select total_price from bookings where tour_departure_id = ?", BigDecimal.class, salida)));
    }

    @Test
    void rechazaToursNoVisiblesONoAprobados() throws Exception {
        jdbc.update("update tours set is_visible = false where id = ?", tour);
        mvc.perform(get("/tours/{id}/salidas", tour)).andExpect(status().isNotFound());
        mvc.perform(confirmacion(1, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isNotFound());
        jdbc.update("update tours set is_visible = true, approval_state = 'PENDIENTE' where id = ?", tour);
        mvc.perform(confirmacion(1, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isNotFound());
        assertEquals(2, cuposRestantes());
    }

    @Test
    void noPermiteComprarSalidasPasadasBloqueadasOSinCupos() throws Exception {
        Long habilitada = salida;
        var noDisponibles = List.of(crearSalida(HOY.minusDays(1), "DISPONIBLE", 2),
                crearSalida(HOY.plusDays(2), "BLOQUEADO", 2), crearSalida(HOY.plusDays(3), "AGOTADO", 0));
        for (Long id : noDisponibles) {
            salida = id;
            mvc.perform(confirmacion(1, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                    .andExpect(status().isConflict());
            assertEquals(0, cantidadReservas());
        }
        salida = habilitada;
        mvc.perform(confirmacion(3, "17.25").with(user(primerTurista).roles("TURISTA")).with(csrf()))
                .andExpect(status().isConflict());
        jdbc.update("update tours_departures set departure_state = 'BLOQUEADO' where id = ?", salida);
        mvc.perform(get("/tours/{id}/salidas", tour)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void revierteReservaYCuposAnteUnErrorDeLaTransaccion() {
        assertThrows(DataAccessException.class, () -> transaccion.executeWithoutResult(estado -> {
            compras.confirmar(tour, primerTurista, new Confirmacion(salida, 2, new BigDecimal("17.25")));
            entidades.flush();
            assertEquals(1, cantidadReservas());
            assertEquals(0, cuposRestantes());
            jdbc.queryForObject("select 1 / 0", Integer.class);
        }));
        assertEquals(0, cantidadReservas());
        assertEquals(2, cuposRestantes());
        assertEquals("DISPONIBLE", jdbc.queryForObject("select departure_state from tours_departures where id = ?", String.class, salida));
    }

    @Test
    void evitaSobreventaConDosTuristasSimultaneos() throws Exception {
        assertEquals(List.of(201, 409), confirmarEnParalelo(primerTurista, segundoTurista));
        assertEquals(1, cantidadReservas());
        assertEquals(0, cuposRestantes());
    }

    @Test
    void deduplicaConfirmacionesSimultaneasDelMismoTurista() throws Exception {
        assertEquals(List.of(200, 201), confirmarEnParalelo(primerTurista, primerTurista));
        assertEquals(1, cantidadReservas());
        assertEquals(0, cuposRestantes());
    }

    private List<Integer> confirmarEnParalelo(String primero, String segundo) throws Exception {
        var tareas = Executors.newFixedThreadPool(2);
        var preparados = new CountDownLatch(2);
        var comenzar = new CountDownLatch(1);
        try {
            var primera = tareas.submit(tarea(primero, preparados, comenzar));
            var segunda = tareas.submit(tarea(segundo, preparados, comenzar));
            assertTrue(preparados.await(5, TimeUnit.SECONDS));
            comenzar.countDown();
            return List.of(primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS)).stream().sorted().toList();
        } finally {
            tareas.shutdownNow();
        }
    }

    private Callable<Integer> tarea(String correo, CountDownLatch preparados, CountDownLatch comenzar) {
        return () -> {
            preparados.countDown();
            assertTrue(comenzar.await(5, TimeUnit.SECONDS));
            return mvc.perform(confirmacion(2, "17.25").with(user(correo).roles("TURISTA")).with(csrf()))
                    .andReturn().getResponse().getStatus();
        };
    }

    private MockHttpServletRequestBuilder confirmacion(int participantes, String precio) {
        return post("/tours/{id}/reservas", tour).contentType("application/json").content("""
                {"salidaId":%d, "participantes":%d, "precioVisto":"%s"}
                """.formatted(salida, participantes, precio));
    }

    private Long crearSalida(LocalDate fecha, String estado, int cupos) {
        return jdbc.queryForObject("""
                insert into tours_departures (tour_id, date, start_time, language, departure_state, price, quotas)
                values (?, ?, ?, 'Español', ?, 17.25, ?) returning id
                """, Long.class, tour, fecha, fecha.atTime(9, 30), estado, cupos);
    }

    private String crearTurista() {
        String correo = UUID.randomUUID() + "@ejemplo.test";
        Long usuario = jdbc.queryForObject("""
                insert into users (firstname, lastname, email, password, role, is_active, creation_date)
                values ('Turista', 'Prueba', ?, 'sin-ingreso', 'TURISTA', true, ?) returning id
                """, Long.class, correo, HOY);
        jdbc.update("insert into tourists (user_id) values (?)", usuario);
        return correo;
    }

    private int cantidadReservas() {
        return jdbc.queryForObject("select count(*) from bookings where tour_departure_id = ?", Integer.class, salida);
    }

    private int cuposRestantes() {
        return jdbc.queryForObject("select quotas from tours_departures where id = ?", Integer.class, salida);
    }
}
