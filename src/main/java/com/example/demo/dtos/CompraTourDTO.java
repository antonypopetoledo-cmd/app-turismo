package com.example.demo.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public final class CompraTourDTO {
    private CompraTourDTO() {}

    public record Salida(Long id, LocalDate fecha, LocalTime hora, String idioma, String precio, int cupos) {}

    public record Confirmacion(
            @NotNull @Positive Long salidaId,
            @NotNull @Min(1) @Max(20) Integer participantes,
            @NotNull @DecimalMin("0") @Digits(integer = 36, fraction = 2) BigDecimal precioVisto) {}

    public record Resultado(Long reservaId, boolean existente) {}
}
