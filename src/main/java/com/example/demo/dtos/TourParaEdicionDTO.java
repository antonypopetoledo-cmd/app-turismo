package com.example.demo.dtos;

import com.example.demo.models.Tour;
import com.example.demo.models.TourStop;
import java.util.List;

public record TourParaEdicionDTO(Tour tour, List<TourStop> paradas, List<FotoTourDTO> fotos,
                                ResumenPrecios precios, boolean mismoPunto) {
    public record ResumenPrecios(long totalSalidas, long salidasEditables, long salidasConReserva) {
        public boolean permiteCambiarPrecio() {
            return totalSalidas == 0 || salidasEditables > 0;
        }
    }
}
