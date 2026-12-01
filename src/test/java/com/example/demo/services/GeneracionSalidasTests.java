package com.example.demo.services;

import static org.junit.jupiter.api.Assertions.*;

import com.example.demo.dtos.RegisterTourDTO;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GeneracionSalidasTests {
    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);

    @Test
    void generaSoloLosDiasElegidosConAmbosExtremosIncluidos() {
        var datos = disponibilidad(HOY, HOY.plusDays(7), Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        assertEquals(List.of(HOY, HOY.plusDays(4), HOY.plusDays(7)), TourService.generarFechas(datos, HOY));
        var hastaElLimite = disponibilidad(HOY, HOY.plusDays(365), EnumSet.allOf(DayOfWeek.class));
        assertEquals(366, TourService.generarFechas(hastaElLimite, HOY).size());
    }

    @Test
    void rechazaRangosPasadosInvertidosLargosOSinSalidas() {
        Set<DayOfWeek> lunes = Set.of(DayOfWeek.MONDAY);
        comprobarError("fechaInicial", disponibilidad(HOY.minusDays(1), HOY, lunes));
        comprobarError("fechaFinal", disponibilidad(HOY.plusDays(1), HOY, lunes));
        comprobarError("fechaFinal", disponibilidad(HOY, HOY.plusDays(366), lunes));
        comprobarError("dias", disponibilidad(HOY.plusDays(1), HOY.plusDays(1), lunes));
    }

    private void comprobarError(String campo, RegisterTourDTO datos) {
        assertEquals(campo, assertThrows(PublicacionTourInvalida.class,
                () -> TourService.generarFechas(datos, HOY)).getCampo());
    }

    private RegisterTourDTO disponibilidad(LocalDate inicial, LocalDate fin, Set<DayOfWeek> dias) {
        return new RegisterTourDTO(null, null, null, null, null, null, null, null,
                null, null, null, null, null, inicial, fin, dias, null, null, null, null);
    }
}
