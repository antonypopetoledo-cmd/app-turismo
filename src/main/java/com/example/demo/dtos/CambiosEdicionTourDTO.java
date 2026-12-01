package com.example.demo.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CambiosEdicionTourDTO(
        @NotNull @Size(max = 21) List<@Positive Long> paradas,
        @NotNull @Size(max = 21) List<@Positive Long> fotos) {
    // Cada lista conserva el orden visual. Un ID nulo representa una fila o un archivo nuevo.
}
