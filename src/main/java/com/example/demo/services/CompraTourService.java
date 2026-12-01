package com.example.demo.services;

import com.example.demo.dtos.CompraTourDTO.Confirmacion;
import com.example.demo.dtos.CompraTourDTO.Resultado;
import com.example.demo.dtos.CompraTourDTO.Salida;
import com.example.demo.models.Booking;
import com.example.demo.models.Booking.BookingState;
import com.example.demo.models.Tour;
import com.example.demo.models.TourDeparture;
import com.example.demo.models.TourDeparture.DepartureState;
import com.example.demo.repositories.BookingRepository;
import com.example.demo.repositories.TourDepartureRepository;
import com.example.demo.repositories.TourRepository;
import com.example.demo.repositories.TouristRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CompraTourService {
    private static final ZoneId ZONA_TOUR = ZoneId.of("America/Lima");
    private final TourRepository tours;
    private final TourDepartureRepository salidas;
    private final TouristRepository turistas;
    private final BookingRepository reservas;

    public CompraTourService(TourRepository tours, TourDepartureRepository salidas,
                             TouristRepository turistas, BookingRepository reservas) {
        this.tours = tours;
        this.salidas = salidas;
        this.turistas = turistas;
        this.reservas = reservas;
    }

    @Transactional(readOnly = true)
    public List<Salida> consultarSalidas(Long tourId) {
        validarTour(tours.findById(tourId).orElse(null));
        var ahora = LocalDateTime.now(ZONA_TOUR);
        return salidas.findByTour_IdAndDepartureStateAndDateAfterAndStartTimeAfterAndQuotasGreaterThanOrderByStartTimeAscIdAsc(
                tourId, DepartureState.DISPONIBLE, ahora.toLocalDate(), ahora, 0).stream()
                .map(salida -> new Salida(salida.getId(), salida.getDate(), salida.getStartTime().toLocalTime(),
                        salida.getLanguage(), salida.getPrice().stripTrailingZeros().toPlainString(), salida.getQuotas()))
                .toList();
    }

    @Transactional
    public Resultado confirmar(Long tourId, String correo, Confirmacion solicitud) {
        var turista = turistas.findByUser_Email(correo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "No se encontró tu perfil de turista."));
        validarTour(tours.buscarParaActualizar(tourId).orElse(null));
        var salida = salidas.buscarParaReserva(solicitud.salidaId(), tourId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La salida no pertenece a este tour o ya no existe."));

        var existente = reservas.findFirstByTourDeparture_IdAndTourist_IdAndBookingStateOrderByIdAsc(
                salida.getId(), turista.getId(), BookingState.CONFIRMADA);
        if (existente.isPresent()) return new Resultado(existente.get().getId(), true);

        var ahora = LocalDateTime.now(ZONA_TOUR);
        int participantes = solicitud.participantes();
        validarSalida(salida, ahora, participantes);
        BigDecimal precio = salida.getPrice();
        if (precio.compareTo(solicitud.precioVisto()) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cambió el precio de la salida. Revisa el nuevo total antes de confirmar.");
        }

        Booking reserva = new Booking();
        reserva.setTourist(turista);
        reserva.setTourDeparture(salida);
        reserva.setCapacity(participantes);
        reserva.setUnitPrice(precio);
        reserva.setTotalPrice(precio.multiply(BigDecimal.valueOf(participantes)));
        reserva.setBookingDate(ahora);
        reserva.setBookingState(BookingState.CONFIRMADA);

        int restantes = salida.getQuotas() - participantes;
        salida.setQuotas(restantes);
        if (restantes == 0) salida.setDepartureState(DepartureState.AGOTADO);
        return new Resultado(reservas.save(reserva).getId(), false);
    }

    private void validarTour(Tour tour) {
        if (tour == null || tour.getApprovalState() != Tour.ApprovalState.APROBADO
                || !Boolean.TRUE.equals(tour.getIsVisible())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Este tour no está disponible para reservar.");
        }
    }

    private void validarSalida(TourDeparture salida, LocalDateTime ahora, int participantes) {
        if (participantes < 1 || participantes > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona entre 1 y 20 participantes.");
        }
        if (!salida.getDate().isAfter(ahora.toLocalDate()) || !salida.getStartTime().isAfter(ahora)
                || salida.getDepartureState() != DepartureState.DISPONIBLE || salida.getQuotas() < participantes) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La salida ya no está disponible para esa cantidad de participantes.");
        }
    }
}
