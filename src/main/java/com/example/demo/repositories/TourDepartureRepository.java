package com.example.demo.repositories;

import com.example.demo.models.TourDeparture;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface TourDepartureRepository extends JpaRepository<TourDeparture, Long> {
    String CON_RESERVA = "exists (select r.id from Booking r where r.tourDeparture = d)";
    String EDITABLE = " where d.tour.id = :tourId and d.startTime >= :ahora and not " + CON_RESERVA;

    long countByTour_Id(Long tourId);

    List<TourDeparture> findByTour_IdAndDepartureStateAndDateAfterAndStartTimeAfterAndQuotasGreaterThanOrderByStartTimeAscIdAsc(
            Long tourId, TourDeparture.DepartureState estado, LocalDate fecha, LocalDateTime ahora, int cupos);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from TourDeparture d where d.id = :salidaId and d.tour.id = :tourId")
    Optional<TourDeparture> buscarParaReserva(@Param("salidaId") Long salidaId, @Param("tourId") Long tourId);

    @Query("select count(d) from TourDeparture d where d.tour.id = :tourId and " + CON_RESERVA)
    long contarConReserva(@Param("tourId") Long tourId);

    @Query("select count(d) from TourDeparture d" + EDITABLE)
    long contarConPrecioEditable(@Param("tourId") Long tourId, @Param("ahora") LocalDateTime ahora);

    @Modifying
    @Query("update TourDeparture d set d.price = :precio" + EDITABLE)
    int actualizarPrecioSinReservas(@Param("tourId") Long tourId, @Param("ahora") LocalDateTime ahora,
                                    @Param("precio") BigDecimal precio);
}
