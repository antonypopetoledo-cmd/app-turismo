package com.example.demo.services;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.demo.services.GeocodificacionService.Coincidencia;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class PublicacionTourPostgresTests {
    private static final String ALTA = "/proveedor/tours/crear";
    private static final String PANEL = "/proveedor/tours";
    private static final String CONSULTA_ENCUENTRO = "Plaza Mayor, Lima";
    private static final String CONSULTA_FIN = "Parque, Lima";
    private static final Coincidencia ENCUENTRO = new Coincidencia("Plaza Mayor, Lima, Perú",
            new BigDecimal("-12.045123456"), new BigDecimal("-77.031987654"));
    private static final Coincidencia FIN = new Coincidencia("Parque, Lima, Perú",
            new BigDecimal("-12.081234567"), new BigDecimal("-77.012345678"));

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entidades;
    @Autowired private ReferenciasGeocodificacion referencias;

    @Test
    @Transactional
    void publicaTodoMuestraConfirmacionYAislaAlPropietario() throws Exception {
        List<String> proveedores = correosProveedores();
        String propietario = proveedores.get(0);
        String otro = proveedores.get(1);
        LocalDate lunes = proximoLunes();
        String titulo = "Publicación de prueba " + UUID.randomUUID();
        UUID inicio = emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO);
        UUID fin = emitir(propietario, CONSULTA_FIN, FIN);
        byte[] primera = AlmacenamientoFotosTourServiceTests.imagen("png", 8, 8);
        byte[] segunda = AlmacenamientoFotosTourServiceTests.imagen("png", 9, 9);
        MockHttpSession sesion = new MockHttpSession();
        String json = formulario(titulo, lunes, inicio).replace("\"mismoPunto\": true", """
                "mismoPunto": false, "finalizacion": {"direccion":"%s","referencia":"%s"}, "indicePortada":1
                """.formatted(CONSULTA_FIN, fin));

        mvc.perform(multipart(ALTA).file(tour(json)).file(foto("primera.png", primera))
                        .file(foto("segunda.png", segunda)).session(sesion)
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf().asHeader()))
                .andExpect(status().isCreated()).andExpect(header().string("Location", PANEL));
        entidades.flush();

        Long id = jdbc.queryForObject("select id from tours where title = ?", Long.class, titulo);
        var general = jdbc.queryForMap("select * from tours where id = ?", id);
        assertEquals("Descripción del tour", general.get("description"));
        assertEquals(ubicacion(), general.get("location_id"));
        assertEquals(propietario, jdbc.queryForObject("""
                select u.email from suppliers s join users u on u.id = s.user_id where s.id = ?
                """, String.class, general.get("supplier_id")));
        assertEquals(3, general.get("duration_hours"));
        assertEquals("APROBADO", general.get("approval_state"));
        assertEquals(true, general.get("is_visible"));
        assertEquals(LocalDate.now(), ((java.sql.Date) general.get("creation_date")).toLocalDate());
        assertEquals(new BigDecimal("50.25"), general.get("total_price"));
        assertEquals(ENCUENTRO.direccion(), general.get("meeting_point_address"));
        assertEquals(FIN.direccion(), general.get("finish_point_address"));
        assertDecimal(ENCUENTRO.latitud(), general.get("meeting_point_latitud"));
        assertDecimal(ENCUENTRO.longitud(), general.get("meeting_point_longitud"));
        assertDecimal(FIN.latitud(), general.get("finish_point_latitud"));
        assertDecimal(FIN.longitud(), general.get("finish_point_longitud"));
        assertEquals("Guía", jdbc.queryForObject("select inclusions from tours_inclusions where tour_id = ?", String.class, id));
        assertEquals("Traslado", jdbc.queryForObject("select exclusions from tours_exclusions where tour_id = ?", String.class, id));
        assertEquals("Agua", jdbc.queryForObject("select recomendations from tours_recommendations where tour_id = ?", String.class, id));
        assertEquals("No mascotas", jdbc.queryForObject("select restrictions from tours_restrictions where tour_id = ?", String.class, id));
        assertEquals(List.of("Mirador", "Museo"), jdbc.queryForList(
                "select name from tour_stops where tour_id = ? and place_id is null and duration is null order by display_order", String.class, id));

        var fotos = jdbc.queryForList("select * from tours_images where tour_id = ? order by display_order", id);
        assertEquals(2, fotos.size());
        assertEquals(Boolean.FALSE, fotos.get(0).get("is_portrait"));
        assertEquals(Boolean.TRUE, fotos.get(1).get("is_portrait"));
        assertArrayEquals(primera, (byte[]) fotos.get(0).get("image_data"));
        assertArrayEquals(segunda, (byte[]) fotos.get(1).get("image_data"));

        var salidas = jdbc.queryForList("select * from tours_departures where tour_id = ? order by date", id);
        assertEquals(3, salidas.size());
        List<LocalDate> fechas = List.of(lunes, lunes.plusDays(2), lunes.plusDays(7));
        for (int indice = 0; indice < fechas.size(); indice++) {
            var salida = salidas.get(indice);
            LocalDate fecha = fechas.get(indice);
            assertEquals(fecha, ((java.sql.Date) salida.get("date")).toLocalDate());
            assertEquals(fecha.atTime(LocalTime.of(9, 30)), ((java.sql.Timestamp) salida.get("start_time")).toLocalDateTime());
            assertEquals("Español", salida.get("language"));
            assertEquals(8, salida.get("quotas"));
            assertEquals(new BigDecimal("50.25"), salida.get("price"));
            assertEquals("DISPONIBLE", salida.get("departure_state"));
        }

        mvc.perform(get(PANEL).session(sesion).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().string(containsString(titulo)))
                .andExpect(content().string(containsString("El tour se publicó correctamente.")));
        mvc.perform(get(PANEL).session(sesion).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(content().string(not(containsString("El tour se publicó correctamente."))));
        mvc.perform(get(PANEL).with(user(otro).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString(titulo))));
        mvc.perform(get("/destinos").param("sort", "id,desc"))
                .andExpect(status().isOk()).andExpect(content().string(containsString(titulo)));
    }

    @Test
    @Transactional
    void reutilizaEncuentroYMarcaAgotadasLasSalidasSinCupos() throws Exception {
        String propietario = correosProveedores().get(0);
        String titulo = "Tour sin cupos " + UUID.randomUUID();
        String datos = formulario(titulo, proximoLunes(), emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO))
                .replace("\"cupos\": 8", "\"cupos\": 0");
        mvc.perform(multipart(ALTA).file(tour(datos)).with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isCreated());
        assertEquals(3, jdbc.queryForObject("""
                select count(*) from tours_departures d join tours t on t.id = d.tour_id
                where t.title = ? and t.meeting_point_address = t.finish_point_address
                  and t.meeting_point_latitud = t.finish_point_latitud and t.meeting_point_longitud = t.finish_point_longitud
                  and d.departure_state = 'AGOTADO' and d.quotas = 0
                """, Integer.class, titulo));
    }

    @Test
    void rechazaRolCsrfDatosInvalidosYReferenciaAjena() throws Exception {
        List<String> proveedores = correosProveedores();
        String propietario = proveedores.get(0);
        String otro = proveedores.get(1);
        String titulo = "No publicado " + UUID.randomUUID();
        String datos = formulario(titulo, proximoLunes(), emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO));
        mvc.perform(multipart(ALTA).file(tour(datos)).with(user(propietario).roles("TURISTA")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(ALTA).file(tour(datos)).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(ALTA).file(tour(datos)).with(user(otro).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("encuentro"));
        mvc.perform(multipart(ALTA).file(tour(datos.replace("50.25", "50.255")))
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("precio"));
        assertEquals(0, jdbc.queryForObject("select count(*) from tours where title = ?", Integer.class, titulo));
    }

    @Test
    void revierteTodasLasFilasSiLaFotoFallaDespuesDeInsertarTourParadasYSalidas() throws Exception {
        String propietario = correosProveedores().get(0);
        String titulo = "Prueba rollback " + UUID.randomUUID();
        String datos = formulario(titulo, proximoLunes(), emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO));
        var antes = contarFilas();
        mvc.perform(multipart(ALTA).file(tour(datos)).file(foto("corrupta.png", new byte[]{1, 2, 3}))
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("fotos"));
        assertEquals(antes, contarFilas());
        assertEquals(0, jdbc.queryForObject("select count(*) from tours where title = ?", Integer.class, titulo));
    }

    private java.util.Map<String, Object> contarFilas() {
        return jdbc.queryForMap("""
                select (select count(*) from tours) tours, (select count(*) from tour_stops) paradas,
                  (select count(*) from tours_departures) salidas, (select count(*) from tours_images) fotos,
                  (select count(*) from tours_inclusions) inclusiones,
                  (select count(*) from tours_exclusions) exclusiones,
                  (select count(*) from tours_recommendations) recomendaciones,
                  (select count(*) from tours_restrictions) restricciones
                """);
    }

    private UUID emitir(String correo, String consulta, Coincidencia coincidencia) {
        return referencias.emitir(correo, consulta, List.of(coincidencia)).get(0).referencia();
    }

    private List<String> correosProveedores() {
        var correos = jdbc.queryForList("select u.email from suppliers s join users u on u.id = s.user_id order by s.id", String.class);
        assertTrue(correos.size() >= 2, "Se necesitan dos proveedores de prueba");
        return correos;
    }

    private Long ubicacion() { return jdbc.queryForObject("select min(id) from locations", Long.class); }

    private LocalDate proximoLunes() { return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)); }

    private String formulario(String titulo, LocalDate lunes, UUID referencia) {
        return """
                {"titulo":"%s","descripcion":"Descripción del tour","ubicacionId":"%d","duracionHoras":3,
                 "inclusiones":["Guía"],"exclusiones":["Traslado"],"recomendaciones":["Agua"],"restricciones":["No mascotas"],
                 "encuentro":{"direccion":"%s","referencia":"%s"},"mismoPunto": true,
                 "paradas":["Mirador","Museo"],"fechaInicial":"%s","fechaFinal":"%s","dias":["MONDAY","WEDNESDAY"],
                 "hora":"09:30","idioma":"Español","cupos": 8,"precio":"50.25"}
                """.formatted(titulo, ubicacion(), CONSULTA_ENCUENTRO, referencia, lunes, lunes.plusDays(7));
    }

    private MockMultipartFile tour(String json) {
        return new MockMultipartFile("tour", "blob", "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile foto(String nombre, byte[] bytes) {
        return new MockMultipartFile("fotos", nombre, "image/png", bytes);
    }

    private void assertDecimal(BigDecimal esperado, Object actual) {
        assertEquals(0, esperado.compareTo((BigDecimal) actual));
    }
}
