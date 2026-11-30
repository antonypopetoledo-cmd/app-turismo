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

    public TourCardDTO(Long id, String locationName, String title, BigDecimal price, Integer durationHours) {
        this.id = id;
        this.locationName = locationName;
        this.title = title;
        this.price = price;
        this.durationHours = durationHours;
    }

    public static TourCardDTO fromEntity(Tour tour) {
        return new TourCardDTO(
                tour.getId(),
                tour.getLocation().getName(),
                tour.getTitle(),
                tour.getTotalPrice(),
                tour.getDurationHours()
        );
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

    

    
    
    
}
