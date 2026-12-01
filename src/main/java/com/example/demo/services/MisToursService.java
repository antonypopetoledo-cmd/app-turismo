package com.example.demo.services;

import com.example.demo.dtos.FotoTourDTO;
import com.example.demo.dtos.ReservaTuristaDTO;
import com.example.demo.models.Booking;
import com.example.demo.models.Booking.BookingState;
import com.example.demo.models.Tour;
import com.example.demo.repositories.BookingRepository;
import com.example.demo.repositories.TourImageRepository;
import com.example.demo.repositories.TouristRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MisToursService {
    private static final ZoneId ZONA_TOUR = ZoneId.of("America/Lima");
    private static final Comparator<Booking> ORDEN_HISTORIAL = Comparator
            .comparing((Booking reserva) -> reserva.getTourDeparture().getStartTime()).reversed()
            .thenComparing(Booking::getId);

    private final TouristRepository turistas;
    private final BookingRepository reservas;
    private final TourImageRepository fotos;

    public MisToursService(TouristRepository turistas, BookingRepository reservas, TourImageRepository fotos) {
        this.turistas = turistas;
        this.reservas = reservas;
        this.fotos = fotos;
    }

    @Transactional(readOnly = true)
    public Listado consultar(String correo, boolean historial) {
        var turista = turistas.findByUser_Email(correo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "No se encontró tu perfil de turista."));
        var ahora = LocalDateTime.now(ZONA_TOUR);
        var seleccionadas = reservas.buscarReservasDelTurista(turista.getId()).stream()
                .filter(reserva -> historial ? !esProxima(reserva, ahora) : esProxima(reserva, ahora));
        var reservasVisibles = (historial ? seleccionadas.sorted(ORDEN_HISTORIAL) : seleccionadas).toList();
        var portadas = buscarPortadas(reservasVisibles);
        return new Listado(turista.getUser().getFirstname(), reservasVisibles.stream()
                .map(reserva -> resumir(reserva, portadas)).toList());
    }

    private boolean esProxima(Booking reserva, LocalDateTime ahora) {
        return reserva.getBookingState() == BookingState.CONFIRMADA
                && !reserva.getTourDeparture().getStartTime().isBefore(ahora);
    }

    private Map<Long, FotoTourDTO> buscarPortadas(List<Booking> reservasVisibles) {
        var idsTours = reservasVisibles.stream().map(reserva -> reserva.getTourDeparture().getTour())
                .filter(tour -> Boolean.TRUE.equals(tour.getIsVisible())
                        && tour.getApprovalState() == Tour.ApprovalState.APROBADO)
                .map(Tour::getId).distinct().toList();
        Map<Long, FotoTourDTO> portadas = new HashMap<>();
        if (!idsTours.isEmpty()) {
            for (var foto : fotos.buscarMetadatos(idsTours)) {
                if (Boolean.TRUE.equals(foto.portada())) portadas.putIfAbsent(foto.tourId(), foto);
            }
        }
        return portadas;
    }

    private ReservaTuristaDTO resumir(Booking reserva, Map<Long, FotoTourDTO> portadas) {
        var salida = reserva.getTourDeparture();
        var tour = salida.getTour();
        var foto = portadas.get(tour.getId());
        return new ReservaTuristaDTO(reserva.getId(), tour.getTitle(), foto == null ? null : foto.getUrl(),
                salida.getStartTime(), reserva.getCapacity(), reserva.getBookingState(), reserva.getBookingDate(),
                salida.getLanguage(), reserva.getUnitPrice(), reserva.getTotalPrice(), tour.getMeetingPointAddress(),
                tour.getMeetingPointLatitud(), tour.getMeetingPointLongitud());
    }

    public record Listado(String nombreTurista, List<ReservaTuristaDTO> reservas) {}
}
