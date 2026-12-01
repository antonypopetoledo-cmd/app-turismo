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
    
    @Size(max = 500)
    @Column(length = 500)
    private String url;

    @Column(name = "image_data", columnDefinition = "bytea")
    private byte[] imageData;

    @Column(name = "content_type", length = 50)
    private String contentType;
    
    @NotNull(message = "Order is mandatory")
    @Min(0)
    @Max(20)
    @Column(name = "display_order")
    private Integer displayOrder;
        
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
        return resolverUrl(id, url);
    }

    public static String resolverUrl(Long id, String url) {
        return url != null ? url : id == null ? null : "/tours/fotos/" + id;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public byte[] getImageData() {
        return imageData;
    }

    public void setImageData(byte[] imageData) {
        this.imageData = imageData;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Boolean getIsPortrait() {
        return isPortrait;
    }

    public void setIsPortrait(Boolean isPortrait) {
        this.isPortrait = isPortrait;
    }

    @Override
    public String toString() {
        return "TourImage{" + "id=" + id + ", tour=" + tour + ", name=" + name + ", url=" + url + ", displayOrder=" + displayOrder + ", isPortrait=" + isPortrait + '}';
    }
    
    
}
