package com.example.demo.services;

import com.example.demo.dtos.FotoTourDTO;
import com.example.demo.dtos.CambiosEdicionTourDTO;
import com.example.demo.dtos.RegisterTourDTO;
import com.example.demo.dtos.ResumenToursProveedorDTO;
import com.example.demo.dtos.TourCardDTO;
import com.example.demo.dtos.TourParaEdicionDTO;
import com.example.demo.dtos.TourParaEdicionDTO.ResumenPrecios;
import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import com.example.demo.models.TourDeparture;
import com.example.demo.models.TourStop;
import com.example.demo.repositories.BookingRepository;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.repositories.SupplierRepository;
import com.example.demo.repositories.TourRepository;
import com.example.demo.repositories.TourDepartureRepository;
import com.example.demo.repositories.TourStopRepository;
import com.example.demo.services.GeocodificacionService.Coincidencia;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TourService {
    private static final int MAXIMO_DIAS_RANGO = 366;
    private static final LocalDate MAXIMA_FECHA = LocalDate.of(9999, 12, 31);
    
    private final TourRepository tourRepo;
    private final SupplierRepository supplierRepo;
    private final LocationRepository locationRepo;
    private final BookingRepository bookingRepo;
    private final AlmacenamientoFotosTourService almacenamientoFotos;
    private final TourStopRepository paradas;
    private final TourDepartureRepository salidas;
    private final ReferenciasGeocodificacion referencias;

    public TourService(
            TourRepository tourRepo,
            SupplierRepository supplierRepo,
            LocationRepository locationRepo,
            BookingRepository bookingRepo,
            AlmacenamientoFotosTourService almacenamientoFotos,
            TourStopRepository paradas,
            TourDepartureRepository salidas,
            ReferenciasGeocodificacion referencias) {
        this.tourRepo = tourRepo;
        this.supplierRepo = supplierRepo;
        this.locationRepo = locationRepo;
        this.bookingRepo = bookingRepo;
        this.almacenamientoFotos = almacenamientoFotos;
        this.paradas = paradas;
        this.salidas = salidas;
        this.referencias = referencias;
    }

    @Transactional
    public void publicarTour(String correoProveedor, RegisterTourDTO datos, List<MultipartFile> fotos) {
        Supplier proveedor = supplierRepo.findByUserEmail(correoProveedor)
                .orElseThrow(() -> new PublicacionTourInvalida("formulario", "Proveedor no encontrado.", HttpStatus.FORBIDDEN));
        LocalDate hoy = LocalDate.now();
        List<LocalDate> fechas = generarFechas(datos, hoy);
        Coincidencia encuentro = verificarPunto(correoProveedor, datos.encuentro(), "encuentro");
        Coincidencia fin = datos.mismoPunto() ? encuentro : verificarPunto(correoProveedor, datos.finalizacion(), "finalizacion");

        Tour tour = new Tour();
        tour.setSupplier(proveedor);
        aplicarDatos(tour, datos, encuentro, fin);
        tour.setIsVisible(true);
        tour.setCreationDate(hoy);
        tour.setTotalPrice(datos.precio());
        tourRepo.save(tour);

        for (int indice = 0; indice < datos.paradas().size(); indice++) {
            guardarParada(new TourStop(), tour, datos.paradas().get(indice), indice);
        }
        salidas.saveAll(fechas.stream().map(fecha -> crearSalida(tour, fecha, datos)).toList());
        guardarFotos(() -> almacenamientoFotos.guardarParaTourNuevo(tour, fotos, datos.indicePortada()));
    }

    @Transactional(readOnly = true)
    public TourParaEdicionDTO cargarEdicion(Long id, String correoProveedor) {
        Tour tour = buscarTourPropio(id, correoProveedor);
        inicializarDatosFormulario(tour);
        boolean mismoPunto = tour.getMeetingPointAddress().equals(tour.getFinishPointAddress())
                && tour.getMeetingPointLatitud().compareTo(tour.getFinishPointLatitud()) == 0
                && tour.getMeetingPointLongitud().compareTo(tour.getFinishPointLongitud()) == 0;
        var precios = new ResumenPrecios(salidas.countByTour_Id(id),
                salidas.contarConPrecioEditable(id, LocalDateTime.now()), salidas.contarConReserva(id));
        return new TourParaEdicionDTO(tour, paradas.findByTour_IdOrderByDisplayOrderAscIdAsc(id),
                almacenamientoFotos.listarMetadatos(List.of(id)), precios, mismoPunto);
    }

    @Transactional
    public void editarTour(Long id, String correoProveedor, RegisterTourDTO datos,
                           CambiosEdicionTourDTO cambios, List<MultipartFile> fotos) {
        // La edición y la reserva bloquean primero el tour y después sus salidas.
        Tour tour = tourRepo.buscarPropioParaActualizar(id, correoProveedor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour no encontrado"));
        var encuentroActual = new Coincidencia(tour.getMeetingPointAddress(), tour.getMeetingPointLatitud(), tour.getMeetingPointLongitud());
        var finActual = new Coincidencia(tour.getFinishPointAddress(), tour.getFinishPointLatitud(), tour.getFinishPointLongitud());
        Coincidencia encuentro = resolverPuntoEditado(correoProveedor, datos.encuentro(), "encuentro", encuentroActual);
        Coincidencia fin = datos.mismoPunto() ? encuentro
                : resolverPuntoEditado(correoProveedor, datos.finalizacion(), "finalizacion", finActual);
        aplicarDatos(tour, datos, encuentro, fin);
        actualizarPrecio(tour, datos.precio());
        editarParadas(tour, datos.paradas(), cambios.paradas());
        guardarFotos(() -> almacenamientoFotos.actualizarGaleria(tour, cambios.fotos(), fotos, datos.indicePortada()));
    }

    private void actualizarPrecio(Tour tour, BigDecimal precio) {
        if (precio == null || tour.getTotalPrice().compareTo(precio) == 0) return;
        int actualizadas = salidas.actualizarPrecioSinReservas(tour.getId(), LocalDateTime.now(), precio);
        if (actualizadas == 0 && salidas.countByTour_Id(tour.getId()) > 0) {
            throw new PublicacionTourInvalida("precio",
                    "No quedan salidas futuras sin reservas. Restablece el precio para guardar los demás cambios.",
                    HttpStatus.CONFLICT);
        }
        tour.setTotalPrice(precio);
    }

    private Tour buscarTourPropio(Long id, String correoProveedor) {
        return tourRepo.findByIdAndSupplier_User_Email(id, correoProveedor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour no encontrado"));
    }

    private void aplicarDatos(Tour tour, RegisterTourDTO datos, Coincidencia encuentro, Coincidencia fin) {
        tour.setLocation(locationRepo.findById(datos.ubicacionId())
                .orElseThrow(() -> new PublicacionTourInvalida("ubicacionId", "Selecciona una ubicación registrada.")));
        tour.setTitle(datos.titulo().strip());
        tour.setDescription(datos.descripcion().strip());
        tour.setDurationHours(datos.duracionHoras());
        tour.setInclusions(limpiarElementos(datos.inclusiones()));
        tour.setExclusions(limpiarElementos(datos.exclusiones()));
        tour.setRecommendations(limpiarElementos(datos.recomendaciones()));
        tour.setRestrictions(limpiarElementos(datos.restricciones()));
        tour.setMeetingPointAddress(encuentro.direccion());
        tour.setMeetingPointLatitud(encuentro.latitud());
        tour.setMeetingPointLongitud(encuentro.longitud());
        tour.setFinishPointAddress(fin.direccion());
        tour.setFinishPointLatitud(fin.latitud());
        tour.setFinishPointLongitud(fin.longitud());
        tour.setApprovalState(Tour.ApprovalState.APROBADO);
    }

    private void guardarFotos(Runnable operacion) {
        try {
            operacion.run();
        } catch (ResponseStatusException error) {
            HttpStatus estado = HttpStatus.valueOf(error.getStatusCode().value());
            throw new PublicacionTourInvalida("fotos", error.getReason(), estado);
        }
    }

    private List<String> limpiarElementos(List<String> elementos) {
        return elementos.stream().map(String::strip).toList();
    }

    private Coincidencia verificarPunto(String proveedor, RegisterTourDTO.Punto punto, String campo) {
        if (punto == null || punto.referencia() == null) {
            throw new PublicacionTourInvalida(campo, "Selecciona y verifica la dirección.");
        }
        Coincidencia coincidencia = referencias.resolver(proveedor, punto.direccion(), punto.referencia())
                .orElseThrow(() -> new PublicacionTourInvalida(campo,
                        "La verificación ya no es válida. Vuelve a verificar la dirección."));
        if (coincidencia.direccion().length() > 255 || coincidencia.latitud().stripTrailingZeros().scale() > 18
                || coincidencia.longitud().stripTrailingZeros().scale() > 18) {
            throw new PublicacionTourInvalida(campo, "No se puede guardar esa coincidencia. Selecciona otra dirección.");
        }
        return coincidencia;
    }

    private Coincidencia resolverPuntoEditado(String proveedor, RegisterTourDTO.Punto punto, String campo,
                                              Coincidencia guardado) {
        if (punto != null && punto.referencia() == null && guardado.direccion().strip().equals(punto.direccion().strip())) {
            return guardado;
        }
        return verificarPunto(proveedor, punto, campo);
    }

    static List<LocalDate> generarFechas(RegisterTourDTO datos, LocalDate hoy) {
        LocalDate inicial = datos.fechaInicial();
        LocalDate fin = datos.fechaFinal();
        if (inicial.isBefore(hoy)) {
            throw new PublicacionTourInvalida("fechaInicial", "La fecha inicial debe ser hoy o posterior.");
        }
        if (fin.isBefore(inicial) || fin.isAfter(MAXIMA_FECHA)) {
            throw new PublicacionTourInvalida("fechaFinal", "Selecciona una fecha final válida, igual o posterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(inicial, fin) >= MAXIMO_DIAS_RANGO) {
            throw new PublicacionTourInvalida("fechaFinal", "El rango admite un máximo de 366 días inclusive.");
        }
        List<LocalDate> fechas = inicial.datesUntil(fin.plusDays(1))
                .filter(fecha -> datos.dias().contains(fecha.getDayOfWeek())).toList();
        if (fechas.isEmpty()) {
            throw new PublicacionTourInvalida("dias", "El rango no contiene ninguno de los días seleccionados.");
        }
        return fechas;
    }

    private void editarParadas(Tour tour, List<String> nombres, List<Long> ids) {
        if (nombres.size() != ids.size()) {
            throw new PublicacionTourInvalida("paradas", "Los identificadores no coinciden con las paradas enviadas.");
        }
        Map<Long, TourStop> existentes = new HashMap<>();
        paradas.findByTour_IdOrderByDisplayOrderAscIdAsc(tour.getId())
                .forEach(parada -> existentes.put(parada.getId(), parada));
        for (int indice = 0; indice < nombres.size(); indice++) {
            Long id = ids.get(indice);
            TourStop parada = id == null ? new TourStop() : existentes.remove(id);
            if (parada == null) {
                throw new PublicacionTourInvalida("paradas", "Hay paradas que no pertenecen al tour o están repetidas.");
            }
            guardarParada(parada, tour, nombres.get(indice), indice);
        }
        paradas.deleteAll(existentes.values());
    }

    private void guardarParada(TourStop parada, Tour tour, String nombre, int indice) {
        parada.setTour(tour);
        parada.setName(nombre.strip());
        parada.setDisplayOrder(indice);
        paradas.save(parada);
    }

    private TourDeparture crearSalida(Tour tour, LocalDate fecha, RegisterTourDTO datos) {
        TourDeparture salida = new TourDeparture();
        salida.setTour(tour);
        salida.setDate(fecha);
        salida.setStartTime(fecha.atTime(datos.hora()));
        salida.setLanguage(datos.idioma().strip());
        salida.setQuotas(datos.cupos());
        salida.setPrice(tour.getTotalPrice());
        salida.setDepartureState(datos.cupos() == 0
                ? TourDeparture.DepartureState.AGOTADO : TourDeparture.DepartureState.DISPONIBLE);
        return salida;
    }
    
    @Transactional(readOnly = true)
    public Page<TourCardDTO> getCatalogTours(Pageable pageable) {
        Page<Tour> toursPage = this.tourRepo.findByApprovalStateAndIsVisibleTrue(Tour.ApprovalState.APROBADO, pageable);
        var portadas = obtenerPortadas(toursPage.getContent());
        return toursPage.map(tour -> TourCardDTO.fromEntity(tour, urlPortada(tour, portadas)));
    }

    @Transactional(readOnly = true)
    public ResumenToursProveedorDTO getResumenToursProveedor(String emailProveedor) {
        Supplier proveedor = this.supplierRepo.findByUserEmail(emailProveedor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
        Long proveedorId = proveedor.getId();

        var tours = this.tourRepo.findToursForSupplier(proveedorId);
        var portadas = obtenerPortadas(tours);
        var listaTours = tours.stream()
                .map(tour -> TourCardDTO.paraPanelProveedor(tour, urlPortada(tour, portadas)))
                .toList();

        return new ResumenToursProveedorDTO(
                listaTours,
                this.tourRepo.countBySupplier_Id(proveedorId),
                this.tourRepo.countBySupplier_IdAndApprovalState(proveedorId, Tour.ApprovalState.APROBADO),
                this.tourRepo.countBySupplier_IdAndApprovalState(proveedorId, Tour.ApprovalState.PENDIENTE),
                this.bookingRepo.contarReservasDelProveedor(proveedorId));
    }

    private Map<Long, FotoTourDTO> obtenerPortadas(List<Tour> tours) {
        var ids = tours.stream().map(Tour::getId).toList();
        Map<Long, FotoTourDTO> portadas = new HashMap<>();
        for (FotoTourDTO foto : almacenamientoFotos.listarMetadatos(ids)) {
            portadas.merge(foto.tourId(), foto, (primera, siguiente) ->
                    Boolean.TRUE.equals(siguiente.portada()) && !Boolean.TRUE.equals(primera.portada())
                            ? siguiente : primera);
        }
        return portadas;
    }

    private String urlPortada(Tour tour, Map<Long, FotoTourDTO> portadas) {
        FotoTourDTO portada = portadas.get(tour.getId());
        return portada == null ? null : portada.getUrl();
    }

        @Transactional(readOnly = true)
    public Tour getTourDetail(Long id) {
        Tour tour = this.tourRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour no encontrado"));

        // Las colecciones son LAZY: se cargan aquí, dentro de la transacción
        Hibernate.initialize(tour.getSupplier());
        inicializarDatosFormulario(tour);
        return tour;
    }

    private void inicializarDatosFormulario(Tour tour) {
        Hibernate.initialize(tour.getLocation());
        Hibernate.initialize(tour.getInclusions());
        Hibernate.initialize(tour.getExclusions());
        Hibernate.initialize(tour.getRecommendations());
        Hibernate.initialize(tour.getRestrictions());

    }
    
    /*
    public Tour getById(Long id) {
        return this.tourRepo.findById(id).orElse(null);
    }
    
    public Page<Tour> getAll(Pageable pageable) {
        return this.tourRepo.findAll(pageable);
    }
    
    
    public Page<TourCardDTO> getAllCards(Pageable pageable) {
        return this.tourRepo.findAll(pageable)
                .map(tour -> TourCardDTO.fromEntity(tour));
    }
    
    public Page<TourCardDTO> getAllCards(Pageable pageable) {
        return this.tourRepo.findAllCards(pageable);
    }
    */
}
