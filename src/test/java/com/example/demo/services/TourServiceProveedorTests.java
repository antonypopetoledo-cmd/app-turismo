package com.example.demo.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.demo.dtos.ResumenToursProveedorDTO;
import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import com.example.demo.repositories.BookingRepository;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.repositories.SupplierRepository;
import com.example.demo.repositories.TourRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TourServiceProveedorTests {

    @Mock
    private TourRepository tourRepo;

    @Mock
    private SupplierRepository proveedorRepo;

    @Mock
    private LocationRepository ubicacionRepo;

    @Mock
    private BookingRepository reservaRepo;

    @Mock
    private AlmacenamientoFotosTourService almacenamientoFotos;

    @InjectMocks
    private TourService servicio;

    @Test
    void resumenConsultaSoloLosToursYReservasDelProveedorAutenticado() {
        Supplier proveedor = new Supplier();
        proveedor.setId(42L);
        when(proveedorRepo.findByUserEmail("proveedor@vaotrip.test"))
                .thenReturn(Optional.of(proveedor));
        when(tourRepo.findToursForSupplier(42L)).thenReturn(List.of());
        when(tourRepo.countBySupplier_Id(42L)).thenReturn(3L);
        when(tourRepo.countBySupplier_IdAndApprovalState(42L, Tour.ApprovalState.APROBADO))
                .thenReturn(1L);
        when(tourRepo.countBySupplier_IdAndApprovalState(42L, Tour.ApprovalState.PENDIENTE))
                .thenReturn(2L);
        when(reservaRepo.contarReservasDelProveedor(42L)).thenReturn(5L);

        ResumenToursProveedorDTO resumen = servicio.getResumenToursProveedor("proveedor@vaotrip.test");

        assertEquals(0, resumen.getTours().size());
        assertEquals(3, resumen.getTotalTours());
        assertEquals(1, resumen.getToursAprobados());
        assertEquals(2, resumen.getToursPendientes());
        assertEquals(5, resumen.getReservasRecibidas());
        verify(tourRepo).findToursForSupplier(42L);
        verify(reservaRepo).contarReservasDelProveedor(42L);
    }
}
