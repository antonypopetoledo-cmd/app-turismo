package com.example.demo.services;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeocodificacionServiceTests {
    private HttpServer servidor;
    private GeocodificacionService servicio;
    private final AtomicInteger consultas = new AtomicInteger();
    private final AtomicReference<String> parametros = new AtomicReference<>();
    private final AtomicReference<String> identificador = new AtomicReference<>();
    private String respuesta = "[]";
    private int estado = 200;

    @BeforeEach
    void prepararServidorLocal() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/search", intercambio -> {
            consultas.incrementAndGet();
            parametros.set(intercambio.getRequestURI().getRawQuery());
            identificador.set(intercambio.getRequestHeaders().getFirst("User-Agent"));
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type", "application/json");
            intercambio.sendResponseHeaders(estado, cuerpo.length);
            try (var salida = intercambio.getResponseBody()) {
                salida.write(cuerpo);
            }
        });
        servidor.start();
        servicio = new GeocodificacionService("http://127.0.0.1:" + servidor.getAddress().getPort(), "VaoTrip-pruebas/1.0");
    }

    @AfterEach
    void cerrarServidorLocal() {
        servidor.stop(0);
    }

    @Test
    void conservaLasCoincidenciasYReutilizaLaConsultaNormalizada() {
        respuesta = """
                [{"display_name":"Plaza Mayor, Lima", "lat":"-12.045", "lon":"-77.031", "osm_id":1},
                 {"display_name":"Plaza Mayor, Cusco", "lat":"-13.516", "lon":"-71.979"}]
                """;
        var coincidencias = servicio.buscar("Jirón + Plaza & Lima");

        assertThat(coincidencias).hasSize(2);
        assertThat(coincidencias.get(0).latitud()).isEqualTo(new BigDecimal("-12.045"));
        assertThat(coincidencias.get(0).longitud()).isEqualTo(new BigDecimal("-77.031"));
        assertThat(servicio.buscar("  jirón  + plaza & lima  ")).isEqualTo(coincidencias);
        assertThat(consultas.get()).isEqualTo(1);
        assertThat(parametros.get()).contains("format=jsonv2", "limit=5", "q=Jir%C3%B3n%20%2B%20Plaza%20%26%20Lima");
        assertThat(identificador.get()).isEqualTo("VaoTrip-pruebas/1.0");
    }

    @Test
    void guardaLasBusquedasSinCoincidenciasYLimitaLasConsultasNuevas() {
        assertThat(servicio.buscar("Sin coincidencias")).isEmpty();
        assertThat(servicio.buscar("Sin coincidencias")).isEmpty();
        assertThatThrownBy(() -> servicio.buscar("Otra dirección"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        assertThat(consultas.get()).isEqualTo(1);
    }

    @Test
    void comunicaLaFaltaDeConexionComoServicioNoDisponible() {
        servidor.stop(0);
        assertThatThrownBy(() -> servicio.buscar("Plaza Mayor"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void comunicaLasRespuestasInvalidasComoServicioNoDisponible() {
        respuesta = """
                [{"display_name":"Plaza Mayor", "lat":"1000", "lon":"-77.031"}]
                """;
        assertThatThrownBy(() -> servicio.buscar("Plaza Mayor"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void pausaLasConsultasCuandoNominatimRechazaPorLimite() {
        estado = 429;
        for (String direccion : new String[]{"Plaza Mayor", "Otra dirección"}) {
            assertThatThrownBy(() -> servicio.buscar(direccion))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        }
        assertThat(consultas.get()).isEqualTo(1);
    }
}
