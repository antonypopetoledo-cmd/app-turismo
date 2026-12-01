package com.example.demo.pruebas;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

@TestConfiguration(proxyBeanMethods = false)
class PostgresDePruebas {
    private static final String BASE = "vaotrip_pruebas";

    @Bean
    EsquemaDePruebas esquemaDePruebas() throws SQLException {
        String url = variable("VAOTRIP_TEST_DB_URL");
        if (!url.matches("jdbc:postgresql://[^/?#]+/" + BASE)) {
            throw new IllegalStateException("VAOTRIP_TEST_DB_URL debe apuntar a /" + BASE + " sin parámetros");
        }
        var postgres = new PGSimpleDataSource();
        postgres.setURL(url);
        postgres.setUser(variable("VAOTRIP_TEST_DB_USER"));
        postgres.setPassword(variable("VAOTRIP_TEST_DB_PASSWORD"));
        postgres.setConnectTimeout(5);
        String nombre = "pruebas_" + UUID.randomUUID().toString().replace("-", "");
        try (var conexion = postgres.getConnection(); var consulta = conexion.createStatement();
                var resultado = consulta.executeQuery("SELECT current_database()")) {
            if (!resultado.next() || !BASE.equals(resultado.getString(1))) {
                throw new IllegalStateException("La conexión de pruebas no llegó a " + BASE);
            }
            consulta.executeUpdate("CREATE SCHEMA " + nombre);
        }
        postgres.setCurrentSchema(nombre);
        return new EsquemaDePruebas(postgres, nombre);
    }

    @Bean
    HikariDataSource dataSource(EsquemaDePruebas esquema) {
        var pool = new HikariDataSource();
        pool.setDataSource(esquema.postgres());
        return pool;
    }

    @Bean
    HibernatePropertiesCustomizer propiedadesHibernate(EsquemaDePruebas esquema) {
        return propiedades -> {
            propiedades.put("hibernate.default_schema", esquema.nombre());
            propiedades.put("hibernate.session_factory.statement_inspector",
                    (org.hibernate.resource.jdbc.spi.StatementInspector) RegistroSql::registrar);
        };
    }

    @Bean
    DatosPrueba datosPrueba(JdbcTemplate jdbc) {
        return new DatosPrueba(jdbc);
    }

    private static String variable(String nombre) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Configura " + nombre + " para las pruebas; no se usa la base habitual");
        }
        return valor;
    }

    record EsquemaDePruebas(PGSimpleDataSource postgres, String nombre) implements AutoCloseable {
        @Override
        public void close() throws SQLException {
            try (var conexion = postgres.getConnection(); var consulta = conexion.createStatement()) {
                consulta.executeUpdate("DROP SCHEMA " + nombre);
            }
        }
    }
}
