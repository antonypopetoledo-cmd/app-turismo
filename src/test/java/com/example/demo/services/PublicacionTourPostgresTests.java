package com.example.demo.services;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.demo.services.GeocodificacionService.Coincidencia;
import com.example.demo.pruebas.DatosPrueba;
import com.example.demo.pruebas.PruebaPostgres;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@PruebaPostgres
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
    @Autowired private DatosPrueba datos;
    private Long ubicacion;

    @BeforeEach
    void prepararUbicacion() {
        ubicacion = datos.crearUbicacion();
    }

    @Test
    void publicaTodoMuestraConfirmacionYAislaAlPropietario() throws Exception {
        assertEquals(0, jdbc.queryForObject("select count(*) from suppliers", Integer.class));
        String propietario = registrarProveedor("10000000001");
        assertEquals(1, jdbc.queryForObject("select count(*) from suppliers", Integer.class));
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

        Long id = jdbc.queryForObject("select id from tours where title = ?", Long.class, titulo);
        var general = jdbc.queryForMap("select * from tours where id = ?", id);
        assertEquals("Descripción del tour", general.get("description"));
        assertEquals(ubicacion, general.get("location_id"));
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
        for (var foto : fotos) {
            assertNull(foto.get("url"));
            assertEquals("image/png", foto.get("content_type"));
        }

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

        String turista = DatosPrueba.correoNuevo();
        datos.crearTurista(turista);
        Long idSalida = (Long) salidas.get(0).get("id");
        mvc.perform(post("/tours/{id}/reservas", id).with(user(turista).roles("TURISTA")).with(csrf())
                        .contentType("application/json").content("""
                                {"salidaId":%d,"participantes":2,"precioVisto":"50.25"}
                                """.formatted(idSalida)))
                .andExpect(status().isCreated());
        assertEquals(6, jdbc.queryForObject("select quotas from tours_departures where id = ?", Integer.class, idSalida));
        mvc.perform(get("/turista/mis-tours").with(user(turista).roles("TURISTA")))
                .andExpect(status().isOk()).andExpect(content().string(containsString(titulo)));

        String otro = registrarProveedor("10000000002");
        assertEquals(2, jdbc.queryForObject("select count(*) from suppliers", Integer.class));
        mvc.perform(get(PANEL).with(user(otro).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString(titulo))));
        mvc.perform(get("/destinos").param("sort", "id,desc"))
                .andExpect(status().isOk()).andExpect(content().string(containsString(titulo)));
    }

    @Test
    @Transactional
    void reutilizaEncuentroYMarcaAgotadasLasSalidasSinCupos() throws Exception {
        String propietario = datos.crearProveedor().correo();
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
        String propietario = datos.crearProveedor().correo();
        String otro = datos.crearProveedor().correo();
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
        String propietario = datos.crearProveedor().correo();
        String titulo = "Prueba rollback " + UUID.randomUUID();
        String datos = formulario(titulo, proximoLunes(), emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO));
        var antes = contarFilas();
        mvc.perform(multipart(ALTA).file(tour(datos)).file(foto("corrupta.png", new byte[]{1, 2, 3}))
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("fotos"));
        assertEquals(antes, contarFilas());
        assertEquals(0, jdbc.queryForObject("select count(*) from tours where title = ?", Integer.class, titulo));
    }

    @Test
    @Transactional
    void editaDatosFotosYPrecioSinModificarSalidasReservadasOPasadas() throws Exception {
        String propietario = datos.crearProveedor().correo();
        String titulo = "Edición de prueba " + UUID.randomUUID();
        byte[] png = AlmacenamientoFotosTourServiceTests.imagen("png", 8, 8);
        Long id = crearTourDePrueba(propietario, titulo, png);
        Long binaria = jdbc.queryForObject("select id from tours_images where tour_id = ?", Long.class, id);
        Long externa = insertarFotoExterna(id, "Foto externa", 1);
        Long quitar = insertarFotoExterna(id, "Foto a quitar", 2);
        List<Long> paradas = jdbc.queryForList("select id from tour_stops where tour_id = ? order by display_order", Long.class, id);
        jdbc.update("update tour_stops set duration = '20 min' where id = ?", paradas.get(1));
        jdbc.update("insert into tour_stop_activities(tour_stop_id, recomendations) values (?, 'Llevar agua')", paradas.get(1));
        jdbc.update("insert into tour_stop_activities(tour_stop_id, recomendations) values (?, 'Se quitará')", paradas.get(0));
        Long salida = jdbc.queryForObject("select min(id) from tours_departures where tour_id = ?", Long.class, id);
        Long salidaPasada = jdbc.queryForObject("select max(id) from tours_departures where tour_id = ?", Long.class, id);
        LocalDate ayer = LocalDate.now().minusDays(1);
        jdbc.update("update tours_departures set date = ?, start_time = ? where id = ?", ayer, ayer.atTime(9, 30), salidaPasada);
        Long reserva = jdbc.queryForObject("""
                insert into bookings(tour_departure_id, tourist_id, capacity, unit_price, total_price, booking_date, booking_state)
                values (?, ?, 2, 50.25, 100.50, now(), 'CONFIRMADA') returning id
                """, Long.class, salida, datos.crearTurista(DatosPrueba.correoNuevo()));
        var salidasAntes = jdbc.queryForList("select * from tours_departures where tour_id = ? order by id", id);
        var reservaAntes = jdbc.queryForMap("select * from bookings where id = ?", reserva);
        var tourAntes = jdbc.queryForMap("select * from tours where id = ?", id);
        jdbc.update("update tours set approval_state = 'PENDIENTE', is_visible = false where id = ?", id);
        entidades.clear();

        String ruta = rutaEdicion(id);
        mvc.perform(get(PANEL).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(content().string(containsString("href=\"" + ruta + "\"")));
        mvc.perform(get(ruta).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Guardar cambios")))
                .andExpect(content().string(containsString("action=\"" + ruta + "\"")))
                .andExpect(content().string(containsString(titulo)))
                .andExpect(content().string(containsString("Plaza Mayor, Lima")))
                .andExpect(content().string(containsString("Guía")))
                .andExpect(content().string(containsString("Museo")))
                .andExpect(content().string(containsString("Foto externa")))
                .andExpect(content().string(containsString("/tours/fotos/" + binaria)))
                .andExpect(content().string(containsString("El nuevo precio se aplicará a 1 salida futura sin reservas.")))
                .andExpect(content().string(containsString("Las salidas que ya tienen reservas conservarán su precio.")))
                .andExpect(content().string(not(containsString("<table"))))
                .andExpect(content().string(not(containsString("id=\"fecha-inicial\""))));

        UUID referenciaFin = emitir(propietario, CONSULTA_FIN, FIN);
        String datos = formularioEdicion("Título actualizado", """
                "mismoPunto": false, "finalizacion": {"direccion":"%s","referencia":"%s"},
                "indicePortada":1, "precio":"1.25", "cupos":1
                """.formatted(CONSULTA_FIN, referenciaFin));
        byte[] nueva = AlmacenamientoFotosTourServiceTests.imagen("png", 9, 9);
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(editar(id, datos, """
                {"paradas":[%d,null], "fotos":["%d",null,"%d"]}
                """.formatted(paradas.get(1), externa, binaria)).file(foto("nueva.png", nueva))
                        .session(sesion).with(user(propietario).roles("PROVEEDOR")).with(csrf().asHeader()))
                .andExpect(status().isNoContent()).andExpect(header().string("Location", PANEL));
        entidades.flush();

        var tour = jdbc.queryForMap("select * from tours where id = ?", id);
        assertEquals("Título actualizado", tour.get("title"));
        assertEquals("Nueva descripción", tour.get("description"));
        assertEquals("APROBADO", tour.get("approval_state"));
        assertEquals(false, tour.get("is_visible"));
        assertEquals(new BigDecimal("1.25"), tour.get("total_price"));
        for (String campo : List.of("supplier_id", "creation_date", "meeting_point_address",
                "meeting_point_latitud", "meeting_point_longitud")) {
            assertEquals(tourAntes.get(campo), tour.get(campo));
        }
        assertEquals(FIN.direccion(), tour.get("finish_point_address"));
        assertDecimal(FIN.latitud(), tour.get("finish_point_latitud"));
        assertDecimal(FIN.longitud(), tour.get("finish_point_longitud"));
        assertEquals("Guía local", jdbc.queryForObject("select inclusions from tours_inclusions where tour_id = ?", String.class, id));
        var paradasEditadas = jdbc.queryForList("select * from tour_stops where tour_id = ? order by display_order", id);
        assertEquals(List.of("Museo renovado", "Plaza"), paradasEditadas.stream().map(fila -> fila.get("name")).toList());
        assertEquals(paradas.get(1), paradasEditadas.get(0).get("id"));
        assertEquals("20 min", paradasEditadas.get(0).get("duration"));
        assertEquals("Llevar agua", jdbc.queryForObject("select recomendations from tour_stop_activities where tour_stop_id = ?", String.class, paradas.get(1)));
        assertEquals(0, jdbc.queryForObject("select count(*) from tour_stop_activities where tour_stop_id = ?", Integer.class, paradas.get(0)));
        var galeria = jdbc.queryForList("select * from tours_images where tour_id = ? order by display_order", id);
        assertEquals(3, galeria.size());
        assertEquals(externa, galeria.get(0).get("id"));
        assertEquals(true, galeria.get(1).get("is_portrait"));
        assertArrayEquals(nueva, (byte[]) galeria.get(1).get("image_data"));
        assertEquals(binaria, galeria.get(2).get("id"));
        assertArrayEquals(png, (byte[]) galeria.get(2).get("image_data"));
        assertEquals(0, jdbc.queryForObject("select count(*) from tours_images where id = ?", Integer.class, quitar));
        for (var fila : salidasAntes) {
            Object salidaId = fila.get("id");
            if (!salidaId.equals(salida) && !salidaId.equals(salidaPasada)) fila.put("price", new BigDecimal("1.25"));
        }
        assertEquals(salidasAntes, jdbc.queryForList("select * from tours_departures where tour_id = ? order by id", id));
        assertEquals(reservaAntes, jdbc.queryForMap("select * from bookings where id = ?", reserva));
        mvc.perform(get(PANEL).session(sesion).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(content().string(containsString("Los cambios del tour se guardaron correctamente.")));
    }

    @Test
    @Transactional
    void bloqueaElPrecioCuandoTodasLasSalidasEstanReservadas() throws Exception {
        String propietario = datos.crearProveedor().correo();
        String titulo = "Precios protegidos " + UUID.randomUUID();
        Long id = crearTourDePrueba(propietario, titulo, AlmacenamientoFotosTourServiceTests.imagen("png", 8, 8));
        jdbc.update("""
                insert into bookings(tour_departure_id, tourist_id, capacity, unit_price, total_price, booking_date, booking_state)
                select d.id, ?, 1, d.price, d.price, now(), 'CONFIRMADA'
                from tours_departures d where d.tour_id = ?
                """, datos.crearTurista(DatosPrueba.correoNuevo()), id);

        mvc.perform(get(rutaEdicion(id)).with(user(propietario).roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("readonly=\"readonly\"")))
                .andExpect(content().string(containsString("El precio no se puede cambiar.")));
        String editado = formularioEdicion("Cambio no permitido", "\"mismoPunto\": true, \"precio\": \"25.00\"");
        mvc.perform(editar(id, editado, "{\"paradas\":[null,null],\"fotos\":[]}")
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errores[0].campo").value("precio"));
        assertEquals(new BigDecimal("50.25"), jdbc.queryForObject("select total_price from tours where id = ?", BigDecimal.class, id));
        assertEquals(0, jdbc.queryForObject("select count(*) from tours_departures where tour_id = ? and price <> 50.25", Integer.class, id));
    }

    @Test
    void otroProveedorNoPuedeAbrirNiGuardarLaEdicion() throws Exception {
        var propietario = datos.crearProveedor();
        String otro = datos.crearProveedor().correo();
        Long id = datos.crearTour(propietario.id(), ubicacion, "Tour para aislar edición");
        String datos = formularioEdicion("Intento ajeno", "\"mismoPunto\": true");
        mvc.perform(get(rutaEdicion(id)).with(user(otro).roles("PROVEEDOR")))
                .andExpect(status().isNotFound());
        mvc.perform(editar(id, datos, "{\"paradas\":[null,null],\"fotos\":[]}")
                        .with(user(otro).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(editar(id, datos, "{\"paradas\":[null,null],\"fotos\":[]}")
                        .with(user(propietario.correo()).roles("PROVEEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void edicionRechazaDireccionNoVerificadaYRevierteCambiosAnteFotoInvalida() throws Exception {
        String propietario = datos.crearProveedor().correo();
        Long id = crearTourDePrueba(propietario, "Tour para probar la reversión", AlmacenamientoFotosTourServiceTests.imagen("png", 8, 8));
        var antes = jdbc.queryForMap("select * from tours where id = ?", id);
        var conteoAntes = contarFilas();
        String datos = formularioEdicion("Edición que no se guarda", "\"mismoPunto\": true")
                .replace(ENCUENTRO.direccion(), (String) antes.get("meeting_point_address"));

        mvc.perform(editar(id, datos.replace((String) antes.get("meeting_point_address"), "Otra dirección"),
                        "{\"paradas\":[null,null],\"fotos\":[]}")
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("encuentro"));
        mvc.perform(editar(id, datos, "{\"paradas\":[null,null],\"fotos\":[null]}")
                        .file(foto("corrupta.png", new byte[]{1, 2, 3}))
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("fotos"));
        assertEquals(antes, jdbc.queryForMap("select * from tours where id = ?", id));
        assertEquals(conteoAntes, contarFilas());
    }

    @Test
    @Transactional
    void rechazaUnaFotoDeOtroTourAunqueElTourEditadoSeaPropio() throws Exception {
        String propietario = datos.crearProveedor().correo();
        String otro = datos.crearProveedor().correo();
        byte[] png = AlmacenamientoFotosTourServiceTests.imagen("png", 8, 8);
        Long id = crearTourDePrueba(propietario, "Galería de prueba", png);
        Long otroTour = crearTourDePrueba(otro, "Galería ajena", png);
        Long fotoAjena = jdbc.queryForObject("select id from tours_images where tour_id = ?", Long.class, otroTour);
        mvc.perform(editar(id, formularioEdicion("No guardado", "\"mismoPunto\": true"),
                        "{\"paradas\":[null,null],\"fotos\":[%d]}".formatted(fotoAjena))
                        .with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("fotos"));
    }

    private Long crearTourDePrueba(String propietario, String titulo, byte[] png) throws Exception {
        UUID referencia = emitir(propietario, CONSULTA_ENCUENTRO, ENCUENTRO);
        mvc.perform(multipart(ALTA).file(tour(formulario(titulo, proximoLunes(), referencia)))
                        .file(foto("portada.png", png)).with(user(propietario).roles("PROVEEDOR")).with(csrf()))
                .andExpect(status().isCreated());
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            entidades.flush();
        }
        return jdbc.queryForObject("select id from tours where title = ?", Long.class, titulo);
    }

    private Long insertarFotoExterna(Long tourId, String nombre, int orden) {
        return jdbc.queryForObject("""
                insert into tours_images(tour_id, name, url, display_order, is_portrait)
                values (?, ?, 'https://example.org/tour.jpg', ?, false) returning id
                """, Long.class, tourId, nombre, orden);
    }

    private String rutaEdicion(Long id) { return "/proveedor/tours/editar/" + id; }

    private MockMultipartHttpServletRequestBuilder editar(Long id, String datos, String cambios) {
        return multipart(rutaEdicion(id)).file(tour(datos)).file(new MockMultipartFile("cambios", "blob",
                "application/json", cambios.getBytes(StandardCharsets.UTF_8)));
    }

    private String formularioEdicion(String titulo, String adicionales) {
        return """
                {"titulo":"%s","descripcion":"Nueva descripción","ubicacionId":%d,"duracionHoras":4,
                 "inclusiones":["Guía local"],"exclusiones":["Bebidas"],"recomendaciones":["Protector solar"],
                 "restricciones":["No mascotas"],"paradas":["Museo renovado","Plaza"],
                 "encuentro":{"direccion":"%s"}, %s}
                """.formatted(titulo, ubicacion, ENCUENTRO.direccion(), adicionales);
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

    private String registrarProveedor(String ruc) throws Exception {
        String correo = DatosPrueba.correoNuevo();
        mvc.perform(post("/registro/proveedor").with(csrf())
                        .param("email", correo).param("password", "solo-pruebas")
                        .param("firstname", "Guía").param("lastname", "Prueba").param("type", "INDEPENDIENTE")
                        .param("country", "Perú").param("ruc", ruc).param("phone", "999000001")
                        .param("businessUrl", "https://example.org"))
                .andExpect(redirectedUrl("/login"));
        return correo;
    }

    private LocalDate proximoLunes() { return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)); }

    private String formulario(String titulo, LocalDate lunes, UUID referencia) {
        return """
                {"titulo":"%s","descripcion":"Descripción del tour","ubicacionId":"%d","duracionHoras":3,
                 "inclusiones":["Guía"],"exclusiones":["Traslado"],"recomendaciones":["Agua"],"restricciones":["No mascotas"],
                 "encuentro":{"direccion":"%s","referencia":"%s"},"mismoPunto": true,
                 "paradas":["Mirador","Museo"],"fechaInicial":"%s","fechaFinal":"%s","dias":["MONDAY","WEDNESDAY"],
                 "hora":"09:30","idioma":"Español","cupos": 8,"precio":"50.25"}
                """.formatted(titulo, ubicacion, CONSULTA_ENCUENTRO, referencia, lunes, lunes.plusDays(7));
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
