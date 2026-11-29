package com.example.demo.configuration;

import com.example.demo.models.Location;
import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.repositories.SupplierRepository;
import com.example.demo.repositories.TourRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class TourDataInitializer implements CommandLineRunner {

    private final TourRepository tourRepo;
    private final SupplierRepository supplierRepo;
    private final LocationRepository locationRepo;

    public TourDataInitializer(
            TourRepository tourRepo,
            SupplierRepository supplierRepo,
            LocationRepository locationRepo) {

        this.tourRepo = tourRepo;
        this.supplierRepo = supplierRepo;
        this.locationRepo = locationRepo;
    }

    private void createTour(
            Supplier supplier,
            String locationName,
            String title,
            String description,
            BigDecimal price,
            Integer duration,
            String meetingAddress,
            String meetingLat,
            String meetingLong,
            String finishAddress,
            String finishLat,
            String finishLong) {

        if (tourRepo.existsByTitleAndSupplier(title, supplier)) {
            return;
        }

        Optional<Location> locationOptional = locationRepo.findByName(locationName);

        if (locationOptional.isEmpty()) {
            System.out.println("No se pudo crear el tour '" + title + "': no existe la ubicación '" + locationName + "'.");
            return;
        }

        Location location = locationOptional.get();

        Tour tour = new Tour();

        tour.setSupplier(supplier);
        tour.setLocation(location);

        tour.setTitle(title);
        tour.setDescription(description);

        tour.getInclusions().add("Guía turístico");
        tour.getInclusions().add("Recorrido turístico");

        tour.getExclusions().add("Alimentación");
        tour.getExclusions().add("Gastos personales");

        tour.getRecommendations().add("Llevar ropa cómoda");
        tour.getRecommendations().add("Llevar protector solar");

        tour.getRestrictions().add("Respetar las indicaciones del guía");

        tour.setMeetingPointAddress(meetingAddress);
        tour.setMeetingPointLatitud(new BigDecimal(meetingLat));
        tour.setMeetingPointLongitud(new BigDecimal(meetingLong));

        tour.setFinishPointAddress(finishAddress);
        tour.setFinishPointLatitud(new BigDecimal(finishLat));
        tour.setFinishPointLongitud(new BigDecimal(finishLong));

        tour.setApprovalState(Tour.ApprovalState.APROBADO);
        tour.setIsVisible(true);

        tour.setCreationDate(LocalDate.now());
        tour.setTotalPrice(price);
        tour.setDurationHours(duration);

        tourRepo.save(tour);
    }

    @Override
    public void run(String... args) throws Exception {

        List<Supplier> suppliers = this.supplierRepo.findAll();
        if (suppliers.isEmpty()) {
            System.out.println("No hay proveedores registrados. Se omite la carga de tours.");
            return;
        }

        List<Location> locations = this.locationRepo.findAll();
        if (locations.isEmpty()) {
            System.out.println("No hay ubicaciones registrados. Se omite la carga de tours.");
            return;
        }

        Supplier s = suppliers.get(0);

        // 1. Centro Histórico de Lima
        createTour(s, "Lima",
                "Centro Histórico de Lima",
                "Descubre la historia de Lima recorriendo sus principales monumentos, plazas coloniales, iglesias y edificios históricos.",
                new BigDecimal("45"), 5,
                "Plaza Mayor de Lima",
                "-12.0464", "-77.0428",
                "Plaza San Martín",
                "-12.0514", "-77.0357");

        // 2. Shopping por Gamarra
        createTour(s, "Lima",
                "Shopping por Gamarra",
                "Recorre el emporio comercial de Gamarra y descubre una gran variedad de tiendas de ropa, textiles y productos peruanos.",
                new BigDecimal("35"), 3,
                "Entrada principal de Gamarra",
                "-12.0658", "-77.0145",
                "Parque Cánepa",
                "-12.0668", "-77.0140");

        // 3. Lima en moto
        createTour(s, "Lima",
                "Lima en moto",
                "Vive una experiencia diferente recorriendo Lima en moto y conoce sus principales atractivos turísticos, avenidas y zonas tradicionales.",
                new BigDecimal("40"), 3,
                "Parque Kennedy, Miraflores",
                "-12.1211", "-77.0297",
                "Malecón de Miraflores",
                "-12.1308", "-77.0355");

        // 4. Islas Ballestas y Paracas
        createTour(s, "Paracas",
                "Islas Ballestas y Paracas",
                "Explora las Islas Ballestas en una excursión en lancha, observa lobos marinos, pingüinos de Humboldt y disfruta de los paisajes naturales de Paracas.",
                new BigDecimal("70"), 5,
                "Muelle El Chaco",
                "-13.8350", "-76.2510",
                "Reserva Nacional de Paracas",
                "-13.8667", "-76.2500");

        // 5. Líneas de Nazca
        createTour(s, "Nazca",
                "Líneas de Nazca",
                "Conoce los misteriosos geoglifos de Nazca y descubre la historia y las teorías sobre estas impresionantes figuras milenarias.",
                new BigDecimal("95"), 3,
                "Aeropuerto María Reiche Neuman",
                "-14.8540", "-74.9615",
                "Centro de Nazca",
                "-14.8263", "-74.9375");

        // 6. Circuito Mágico del Agua
        createTour(s, "Lima",
                "Circuito Mágico del Agua",
                "Disfruta de un recorrido por el Parque de la Reserva y contempla sus impresionantes fuentes ornamentales, espectáculos de luces y agua.",
                new BigDecimal("30"), 2,
                "Entrada del Parque de la Reserva",
                "-12.0708", "-77.0351",
                "Fuente de la Fantasía",
                "-12.0715", "-77.0338");

        // 7. Barranco bohemio
        createTour(s, "Lima",
                "Barranco bohemio",
                "Descubre el encanto de Barranco caminando por sus calles tradicionales, murales artísticos, galerías y el famoso Puente de los Suspiros.",
                new BigDecimal("38"), 3,
                "Parque Municipal de Barranco",
                "-12.1490", "-77.0210",
                "Puente de los Suspiros",
                "-12.1495", "-77.0220");

        // 8. Pachacámac arqueológico
        createTour(s, "Lima",
                "Santuario Arqueológico de Pachacámac",
                "Explora el antiguo santuario de Pachacámac y conoce sus templos, pirámides y la importancia religiosa que tuvo para las culturas prehispánicas.",
                new BigDecimal("55"), 4,
                "Museo de Sitio de Pachacámac",
                "-12.2550", "-76.9000",
                "Templo del Sol",
                "-12.2570", "-76.9005");

        System.out.println("Carga de tours de prueba finalizada correctamente.");
    }
}
