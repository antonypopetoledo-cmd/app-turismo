package com.example.demo.pruebas;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public class DatosPrueba {
    private final JdbcTemplate jdbc;

    DatosPrueba(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Proveedor(Long id, String correo) {}

    public static String correoNuevo() {
        return UUID.randomUUID() + "@ejemplo.test";
    }

    public Proveedor crearProveedor() {
        String correo = correoNuevo();
        Long usuario = crearUsuario(correo, "PROVEEDOR");
        Long id = jdbc.queryForObject("""
                insert into suppliers (user_id, type, ruc, country, phone, business_url)
                values (?, 'INDEPENDIENTE', '10000000001', 'Perú', '999000001', 'https://example.org') returning id
                """, Long.class, usuario);
        return new Proveedor(id, correo);
    }

    public Long crearTurista(String correo) {
        Long usuario = crearUsuario(correo, "TURISTA");
        return jdbc.queryForObject("insert into tourists (user_id) values (?) returning id", Long.class, usuario);
    }

    private Long crearUsuario(String correo, String rol) {
        return jdbc.queryForObject("""
                insert into users (firstname, lastname, email, password, role, is_active, creation_date)
                values ('Usuario', 'Prueba', ?, 'sin-ingreso', ?, true, ?) returning id
                """, Long.class, correo, rol, LocalDate.now());
    }

    public Long crearUbicacion() {
        return jdbc.queryForObject("""
                insert into locations (name, region, country, location_type)
                values (?, 'Lima', 'Perú', 'CIUDAD') returning id
                """, Long.class, "Ubicación " + UUID.randomUUID());
    }

    public Long crearTour(Long proveedor, Long ubicacion, String titulo) {
        return crearTour(proveedor, ubicacion, titulo, true, -12);
    }

    public Long crearTour(Long proveedor, Long ubicacion, String titulo, boolean visible, int latitud) {
        return jdbc.queryForObject("""
                insert into tours (supplier_id, location_id, title, description, meeting_point_address,
                    meeting_point_latitud, meeting_point_longitud, finish_point_address, finish_point_latitud,
                    finish_point_longitud, approval_state, is_visible, creation_date, total_price, duration_hours)
                values (?, ?, ?, 'Tour de prueba', 'Puerta del museo', ?, -77, 'Lima', -12, -77,
                    'APROBADO', ?, ?, 99, 2) returning id
                """, Long.class, proveedor, ubicacion, titulo, latitud, visible, LocalDate.now());
    }
}
