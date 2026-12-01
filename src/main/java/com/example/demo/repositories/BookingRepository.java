package com.example.demo.repositories;

import com.example.demo.models.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository  extends JpaRepository<Booking, Long> {
    @Query("select count(reserva) from Booking reserva where reserva.tourDeparture.tour.supplier.id = :supplierId")
    long contarReservasDelProveedor(@Param("supplierId") Long supplierId);
}
