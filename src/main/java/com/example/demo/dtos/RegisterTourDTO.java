package com.example.demo.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record RegisterTourDTO(
        @NotBlank @Size(max = 500) String titulo,
        @NotBlank @Size(max = 500) String descripcion,
        @NotNull @Positive Long ubicacionId,
        @NotNull @Positive Integer duracionHoras,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 255) String> inclusiones,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 255) String> exclusiones,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 255) String> recomendaciones,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 255) String> restricciones,
        @NotNull @Valid Punto encuentro,
        @NotNull Boolean mismoPunto,
        @Valid Punto finalizacion,
        @NotNull @Size(max = 21) List<@NotBlank @Size(max = 255) String> paradas,
        @PositiveOrZero Integer indicePortada,
        @NotNull LocalDate fechaInicial,
        @NotNull LocalDate fechaFinal,
        @NotEmpty Set<@NotNull DayOfWeek> dias,
        @NotNull LocalTime hora,
        @NotBlank @Size(max = 255) String idioma,
        @NotNull @Min(0) @Max(20) Integer cupos,
        @NotNull @DecimalMin("0") @Digits(integer = 36, fraction = 2) BigDecimal precio) {

    public record Punto(@NotBlank @Size(max = 255) String direccion, @NotNull UUID referencia) {}
}
