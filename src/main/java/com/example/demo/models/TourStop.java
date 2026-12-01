package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tour_stops")
public class TourStop {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is mandatory")
    @Size(max = 255)
    private String name;
    
    @NotNull(message = "Tour is mandatory")
    @ManyToOne
    @JoinColumn(name = "tour_id", nullable = false)        
    private Tour tour;
    
    @ManyToOne(optional = true)
    @JoinColumn(name = "place_id")
    private Place place;
    
    @ElementCollection
    @CollectionTable(name = "tour_stop_activities", joinColumns = @JoinColumn(name = "tour_stop_id"))
    @Column(name = "recomendations")
    private List<String> recommendations = new ArrayList<>();

    @NotNull(message = "Order is mandatory")
    @Min(0)
    @Max(20)    
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;
    
    @Size(max = 255)
    private String duration;

    public TourStop() {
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

    public Tour getTour() {
        return tour;
    }

    public void setTour(Tour tour) {
        this.tour = tour;
    }

    public Place getPlace() {
        return place;
    }

    public void setPlace(Place place) {
        this.place = place;
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<String> recommendations) {
        this.recommendations = recommendations;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    @Override
    public String toString() {
        return "TourStop{" + "id=" + id + ", name=" + name + ", tour=" + tour + ", place=" + place + ", recommendations=" + recommendations + ", displayOrder=" + displayOrder + ", duration=" + duration + '}';
    }
    
    
}
