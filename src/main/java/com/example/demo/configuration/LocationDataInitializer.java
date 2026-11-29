package com.example.demo.configuration;

import com.example.demo.models.Location;
import com.example.demo.repositories.LocationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class LocationDataInitializer implements CommandLineRunner {

    private final LocationRepository repo;

    public LocationDataInitializer(LocationRepository repo) {
        this.repo = repo;
    }

    private void createLocation(String name, String region) {

        if (this.repo.findByName(name).isPresent()) {
            return;
        }

        Location location = new Location();
        location.setName(name);
        location.setRegion(region);
        location.setCountry("Perú");
        location.setLocationType(Location.LocationType.CIUDAD);

        this.repo.save(location);
    }

    @Override
    public void run(String... args) {
        createLocation("Lima", "Lima");
        createLocation("Paracas", "Ica");
        createLocation("Nazca", "Ica");
        createLocation("Ica", "Ica");
        createLocation("Cusco", "Cusco");

        System.out.println("Ubicaciones inicializadas.");
    }
}
