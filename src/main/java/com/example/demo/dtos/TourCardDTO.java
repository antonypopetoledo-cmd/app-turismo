package com.example.demo.dtos;

import com.example.demo.models.Tour;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class TourCardDTO {
    
    @NotBlank
    @Size(min = 2, max = 255)
    private String locationName;
    
    @NotBlank
    @Size(min = 2, max = 255)
    private String title;
    
    
    private Integer durationHours;
    
    @NotNull    
    @DecimalMin(value = "0.0")
    private BigDecimal price;

    /*
    @NotBlank
    @Size(min = 2, max = 255)
    private String portraitImageUrl;
    */

    private Long id;
    private String description;
    private Tour.ApprovalState approvalState;
    private Boolean visible;
    private String portraitImageUrl;

    public TourCardDTO(Long id, String locationName, String title, BigDecimal price, Integer durationHours) {
        this.id = id;
        this.locationName = locationName;
        this.title = title;
        this.price = price;
        this.durationHours = durationHours;
    }

    public static TourCardDTO fromEntity(Tour tour, String urlPortada) {
        TourCardDTO tarjeta = new TourCardDTO(
                tour.getId(),
                tour.getLocation().getName(),
                tour.getTitle(),
                tour.getTotalPrice(),
                tour.getDurationHours()
        );
        tarjeta.portraitImageUrl = urlPortada;
        return tarjeta;
    }

    public static TourCardDTO paraPanelProveedor(Tour tour, String urlPortada) {
        TourCardDTO tarjeta = fromEntity(tour, urlPortada);
        tarjeta.description = tour.getDescription();
        tarjeta.approvalState = tour.getApprovalState();
        tarjeta.visible = tour.getIsVisible();
        return tarjeta;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    /*
    public Integer getHours() {
        return hours;
    }

    public void setHours(Integer hours) {
        this.hours = hours;
    }
    */

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
    
    
    /*
    public String getPortraitImageUrl() {
        return portraitImageUrl;
    }

    public void setPortraitImageUrl(String portraitImageUrl) {
        this.portraitImageUrl = portraitImageUrl;
    }
*/

    public Integer getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(Integer durationHours) {
        this.durationHours = durationHours;
    }

    public String getDescription() {
        return description;
    }

    public Tour.ApprovalState getApprovalState() {
        return approvalState;
    }

    public Boolean getVisible() {
        return visible;
    }

    public String getPortraitImageUrl() {
        return portraitImageUrl;
    }

    

    
    
    
}
