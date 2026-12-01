package com.example.demo.dtos;

import java.util.List;

public class ResumenToursProveedorDTO {

    private final List<TourCardDTO> tours;
    private final long totalTours;
    private final long toursAprobados;
    private final long toursPendientes;
    private final long reservasRecibidas;

    public ResumenToursProveedorDTO(
            List<TourCardDTO> tours,
            long totalTours,
            long toursAprobados,
            long toursPendientes,
            long reservasRecibidas) {
        this.tours = tours;
        this.totalTours = totalTours;
        this.toursAprobados = toursAprobados;
        this.toursPendientes = toursPendientes;
        this.reservasRecibidas = reservasRecibidas;
    }

    public List<TourCardDTO> getTours() {
        return tours;
    }

    public long getTotalTours() {
        return totalTours;
    }

    public long getToursAprobados() {
        return toursAprobados;
    }

    public long getToursPendientes() {
        return toursPendientes;
    }

    public long getReservasRecibidas() {
        return reservasRecibidas;
    }
}
