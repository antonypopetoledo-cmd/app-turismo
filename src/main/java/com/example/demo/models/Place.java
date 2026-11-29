package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "places")
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is mandatory")
    @Size(max = 255)
    private String name;
    
    /*
    @OneToOne
    @JoinColumn(name = "place_id")
    private Place previousPlace;
    */
    
    @NotNull(message = "Location is mandatory")
    @ManyToOne
    @JoinColumn(name = "location_id", nullable = false)        
    private Location location;

    public enum PlaceType {
        HOTEL,
        RESTAURANTE,
        PUEBLO,
        SITIO_ARQUEOLOGICO,
        AREA_NATURAL,
        CARRETERA,
        AEREOPUERTO,
        PUERTO,
        PLAYA
    }

    @NotNull(message = "Place type is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceType locationType;
    
    @OneToMany(mappedBy = "place")
    private List<TourStop> tourStops = new ArrayList<>();


    public Place() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /*
    public Place getPreviousPlace() {
        return previousPlace;
    }

    public void setPreviousPlace(Place previousPlace) {
        this.previousPlace = previousPlace;
    }
*/

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public PlaceType getLocationType() {
        return locationType;
    }

    public void setLocationType(PlaceType locationType) {
        this.locationType = locationType;
    }

    public List<TourStop> getTourStops() {
        return tourStops;
    }

    public void setTourStops(List<TourStop> tourStops) {
        this.tourStops = tourStops;
    }

    @Override
    public String toString() {
        return "Place{" + "id=" + id + ", name=" + name + ", location=" + location + ", locationType=" + locationType + ", tourStops=" + tourStops + '}';
    }

     
}
