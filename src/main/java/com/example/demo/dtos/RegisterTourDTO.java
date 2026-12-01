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
        @NotNull(groups = Alta.class) LocalDate fechaInicial,
        @NotNull(groups = Alta.class) LocalDate fechaFinal,
        @NotEmpty(groups = Alta.class) Set<@NotNull(groups = Alta.class) DayOfWeek> dias,
        @NotNull(groups = Alta.class) LocalTime hora,
        @NotBlank(groups = Alta.class) @Size(max = 255, groups = Alta.class) String idioma,
        @NotNull(groups = Alta.class) @Min(value = 0, groups = Alta.class) @Max(value = 20, groups = Alta.class) Integer cupos,
        @NotNull(groups = Alta.class) @DecimalMin("0") @Digits(integer = 36, fraction = 2) BigDecimal precio) {

    public interface Alta {}

    public record Punto(@NotBlank @Size(max = 255) String direccion, UUID referencia) {}
}
