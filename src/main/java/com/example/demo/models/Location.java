package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "locations")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is mandatory")
    @Size(max = 255)
    private String name;

    @NotBlank(message = "Region is mandatory")
    @Size(max = 255)
    private String region;

    @NotBlank(message = "Country is mandatory")
    @Size(max = 255)
    private String country;

    public enum LocationType {
        CIUDAD,
        PUEBLO,
        SITIO_ARQUEOLOGICO,
        AREA_NATURAL
    }

    @NotNull(message = "Location type is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LocationType locationType;

    @OneToMany(mappedBy = "location")
    private List<Tour> tours = new ArrayList<>();

    @OneToMany(mappedBy = "location")
    private List<Place> places = new ArrayList<>();

    public Location() {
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

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public LocationType getLocationType() {
        return locationType;
    }

    public void setLocationType(LocationType locationType) {
        this.locationType = locationType;
    }

    public List<Place> getPlaces() {
        return places;
    }

    public void setPlaces(List<Place> places) {
        this.places = places;
    }

    public List<Tour> getTours() {
        return tours;
    }

    public void setTours(List<Tour> tours) {
        this.tours = tours;
    }

    @Override
    public String toString() {
        return "Location{" + "id=" + id + ", name=" + name + ", region=" + region + ", country=" + country + ", locationType=" + locationType + ", tours=" + tours + ", places=" + places + '}';
    }

}
