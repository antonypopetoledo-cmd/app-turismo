package com.example.demo.repositories;

import com.example.demo.models.Booking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository  extends JpaRepository<Booking, Long> {
    Optional<Booking> findFirstByTourDeparture_IdAndTourist_IdAndBookingStateOrderByIdAsc(
            Long salidaId, Long turistaId, Booking.BookingState estado);

    @Query("""
            select reserva from Booking reserva
            join fetch reserva.tourDeparture salida
            join fetch salida.tour
            where reserva.tourist.id = :turistaId
            order by salida.startTime asc, reserva.id asc
            """)
    List<Booking> buscarReservasDelTurista(@Param("turistaId") Long turistaId);

    @Query("select count(reserva) from Booking reserva where reserva.tourDeparture.tour.supplier.id = :supplierId")
    long contarReservasDelProveedor(@Param("supplierId") Long supplierId);
}
