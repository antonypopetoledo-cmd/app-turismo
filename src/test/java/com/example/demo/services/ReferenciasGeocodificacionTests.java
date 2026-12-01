package com.example.demo.services;

import static org.junit.jupiter.api.Assertions.*;

import com.example.demo.services.GeocodificacionService.Coincidencia;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ReferenciasGeocodificacionTests {
    @Test
    void vinculaCadaCoincidenciaASuProveedorConsultaYVigencia() {
        AtomicLong reloj = new AtomicLong();
        var servicio = new ReferenciasGeocodificacion(reloj::get);
        var primera = new Coincidencia("Primera", new BigDecimal("-12.045123"), new BigDecimal("-77.031987"));
        var segunda = new Coincidencia("Segunda", new BigDecimal("-15.145123"), new BigDecimal("-71.231987"));
        var resultados = servicio.emitir("proveedor", "Plaza  Mayor", List.of(primera, segunda));
        UUID referencia = resultados.get(1).referencia();

        assertNotEquals(resultados.get(0).referencia(), referencia);
        assertEquals(segunda, servicio.resolver("proveedor", "  plaza mayor  ", referencia).orElseThrow());
        assertTrue(servicio.resolver("otro", "Plaza Mayor", referencia).isEmpty());
        assertTrue(servicio.resolver("proveedor", "Otro lugar", referencia).isEmpty());
        assertTrue(servicio.resolver("proveedor", "Plaza Mayor", UUID.randomUUID()).isEmpty());

        reloj.set(Duration.ofMinutes(30).toNanos());
        assertTrue(servicio.resolver("proveedor", "Plaza Mayor", referencia).isEmpty());
    }
}
