package com.example.demo.dtos;

import com.example.demo.models.Booking.BookingState;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservaTuristaDTO(Long id, String tour, String portada, LocalDateTime salida,
        int participantes, BookingState estado, LocalDateTime fechaReserva, String idioma,
        BigDecimal precioUnitario, BigDecimal precioTotal, String puntoEncuentro,
        BigDecimal latitud, BigDecimal longitud) {

    public String etiquetaEstado() {
        return switch (estado) {
            case CONFIRMADA -> "Confirmada";
            case FINALIZADA -> "Finalizada";
            case CANCELADA -> "Cancelada";
        };
    }

    public boolean ubicable() {
        return estado != BookingState.CANCELADA && latitud != null && longitud != null
                && latitud.abs().compareTo(BigDecimal.valueOf(90)) <= 0
                && longitud.abs().compareTo(BigDecimal.valueOf(180)) <= 0;
    }
}
