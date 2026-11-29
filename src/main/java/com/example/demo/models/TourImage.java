package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "tours_images")
public class TourImage {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "Tour is mandatory")
    @ManyToOne
    @JoinColumn(name = "tour_id", nullable = false)        
    private Tour tour;
    
    @NotBlank(message = "Name is mandatory")
    @Size(max = 255)
    private String name;
    
    @NotBlank(message = "Url is mandatory")
    @Size(max = 500)
    private String url;
    
    @NotNull(message = "Order is mandatory")    
    @Min(0)
    @Max(20)
    private Integer order;
        
    private Boolean isPortrait;

    public TourImage() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Tour getTour() {
        return tour;
    }

    public void setTour(Tour tour) {
        this.tour = tour;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }

    public Boolean getIsPortrait() {
        return isPortrait;
    }

    public void setIsPortrait(Boolean isPortrait) {
        this.isPortrait = isPortrait;
    }

    @Override
    public String toString() {
        return "TourImage{" + "id=" + id + ", tour=" + tour + ", name=" + name + ", url=" + url + ", order=" + order + ", isPortrait=" + isPortrait + '}';
    }
    
    
}
