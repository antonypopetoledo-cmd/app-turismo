package com.example.demo.services;

import com.example.demo.services.GeocodificacionService.Coincidencia;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;
import org.springframework.stereotype.Service;

@Service
public class ReferenciasGeocodificacion {
    private static final long VIGENCIA = Duration.ofMinutes(30).toNanos();
    private static final int MAXIMO_REFERENCIAS = 5000;
    private final Map<UUID, Verificacion> verificaciones = new LinkedHashMap<>();
    private final LongSupplier relojMonotono;

    public ReferenciasGeocodificacion() {
        this(System::nanoTime);
    }

    ReferenciasGeocodificacion(LongSupplier relojMonotono) {
        this.relojMonotono = relojMonotono;
    }

    public synchronized List<Resultado> emitir(String proveedor, String direccion, List<Coincidencia> coincidencias) {
        long ahora = relojMonotono.getAsLong();
        verificaciones.values().removeIf(verificacion -> ahora - verificacion.instante() >= VIGENCIA);
        String consulta = normalizar(direccion);
        return coincidencias.stream().map(coincidencia -> {
            UUID referencia = UUID.randomUUID();
            verificaciones.put(referencia, new Verificacion(proveedor, consulta, coincidencia, ahora));
            if (verificaciones.size() > MAXIMO_REFERENCIAS) {
                verificaciones.remove(verificaciones.keySet().iterator().next());
            }
            return new Resultado(coincidencia.direccion(), coincidencia.latitud(), coincidencia.longitud(), referencia);
        }).toList();
    }

    public synchronized Optional<Coincidencia> resolver(String proveedor, String direccion, UUID referencia) {
        Verificacion verificacion = verificaciones.get(referencia);
        if (verificacion == null || relojMonotono.getAsLong() - verificacion.instante() >= VIGENCIA
                || !verificacion.proveedor().equals(proveedor)
                || !verificacion.consulta().equals(normalizar(direccion))) {
            return Optional.empty();
        }
        return Optional.of(verificacion.coincidencia());
    }

    private String normalizar(String direccion) {
        return direccion.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public record Resultado(String direccion, BigDecimal latitud, BigDecimal longitud, UUID referencia) {}

    private record Verificacion(String proveedor, String consulta, Coincidencia coincidencia, long instante) {}
}
