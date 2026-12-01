package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tours")
public class Tour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Supplier is mandatory")
    @ManyToOne
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @NotNull(message = "Location is mandatory")
    @ManyToOne
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @NotBlank(message = "Title is mandatory")
    @Size(max = 500)
    private String title;

    @NotBlank(message = "Description is mandatory")
    @Size(max = 500)
    private String description;

    @ElementCollection
    @CollectionTable(name = "tours_inclusions", joinColumns = @JoinColumn(name = "tour_id"))
    @Column(name = "inclusions")
    @NotEmpty(message = "Inclusions are mandatory")
    private List<String> inclusions = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "tours_exclusions", joinColumns = @JoinColumn(name = "tour_id"))
    @Column(name = "exclusions")
    @NotEmpty(message = "Exclusions are mandatory")
    private List<String> exclusions = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "tours_recommendations", joinColumns = @JoinColumn(name = "tour_id"))
    @Column(name = "recomendations")
    @NotEmpty(message = "Recommendations are mandatory")
    private List<String> recommendations = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "tours_restrictions", joinColumns = @JoinColumn(name = "tour_id"))
    @Column(name = "restrictions")
    @NotEmpty(message = "Restrictions are mandatory")
    private List<String> restrictions = new ArrayList<>();

    @NotBlank(message = "Meeting point address is mandatory")
    private String meetingPointAddress;

    @NotNull(message = "Meeting point latitude is mandatory")
    @Column(precision = 38, scale = 18)
    private BigDecimal meetingPointLatitud;

    @NotNull(message = "Meeting point longitud is mandatory")
    @Column(precision = 38, scale = 18)
    private BigDecimal meetingPointLongitud;

    @NotBlank(message = "Finish point address is mandatory")
    private String finishPointAddress;

    @NotNull(message = "Finish point latitude is mandatory")
    @Column(precision = 38, scale = 18)
    private BigDecimal finishPointLatitud;

    @NotNull(message = "Finish point longitud is mandatory")
    @Column(precision = 38, scale = 18)
    private BigDecimal finishPointLongitud;

    public enum ApprovalState {
        APROBADO,
        PENDIENTE,
        DESAPROBADO
    }

    @NotNull(message = "Approval state is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalState approvalState;

    @NotNull(message = "Visibility is mandatory")
    private Boolean isVisible;

    @NotNull(message = "Creation date is mandatory")
    private LocalDate creationDate;

    @OneToMany(mappedBy = "tour")
    private List<TourStop> tourStops = new ArrayList<>();

    @OneToMany(mappedBy = "tour")
    private List<TourImage> tourImages = new ArrayList<>();
    
    @OneToMany(mappedBy = "tour")
    private List<TourDeparture> tourDepartures = new ArrayList<>();

    @NotNull(message = "Total price is mandatory")
    private BigDecimal totalPrice;
    
    @NotNull(message = "Duration hours is mandatory")
    private Integer durationHours;
    
    public Tour() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getInclusions() {
        return inclusions;
    }

    public void setInclusions(List<String> inclusions) {
        this.inclusions = inclusions;
    }

    public List<String> getExclusions() {
        return exclusions;
    }

    public void setExclusions(List<String> exclusions) {
        this.exclusions = exclusions;
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<String> recommendations) {
        this.recommendations = recommendations;
    }

    public List<String> getRestrictions() {
        return restrictions;
    }

    public void setRestrictions(List<String> restrictions) {
        this.restrictions = restrictions;
    }

    public String getMeetingPointAddress() {
        return meetingPointAddress;
    }

    public void setMeetingPointAddress(String meetingPointAddress) {
        this.meetingPointAddress = meetingPointAddress;
    }

    public BigDecimal getMeetingPointLatitud() {
        return meetingPointLatitud;
    }

    public void setMeetingPointLatitud(BigDecimal meetingPointLatitud) {
        this.meetingPointLatitud = meetingPointLatitud;
    }

    public BigDecimal getMeetingPointLongitud() {
        return meetingPointLongitud;
    }

    public void setMeetingPointLongitud(BigDecimal meetingPointLongitud) {
        this.meetingPointLongitud = meetingPointLongitud;
    }

    public String getFinishPointAddress() {
        return finishPointAddress;
    }

    public void setFinishPointAddress(String finishPointAddress) {
        this.finishPointAddress = finishPointAddress;
    }

    public BigDecimal getFinishPointLatitud() {
        return finishPointLatitud;
    }

    public void setFinishPointLatitud(BigDecimal finishPointLatitud) {
        this.finishPointLatitud = finishPointLatitud;
    }

    public BigDecimal getFinishPointLongitud() {
        return finishPointLongitud;
    }

    public void setFinishPointLongitud(BigDecimal finishPointLongitud) {
        this.finishPointLongitud = finishPointLongitud;
    }

    public ApprovalState getApprovalState() {
        return approvalState;
    }

    public void setApprovalState(ApprovalState approvalState) {
        this.approvalState = approvalState;
    }

    public Boolean getIsVisible() {
        return isVisible;
    }

    public void setIsVisible(Boolean isVisible) {
        this.isVisible = isVisible;
    }

    public LocalDate getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDate creationDate) {
        this.creationDate = creationDate;
    }

    public List<TourStop> getTourStops() {
        return tourStops;
    }

    public void setTourStops(List<TourStop> tourStops) {
        this.tourStops = tourStops;
    }

    public List<TourImage> getTourImages() {
        return tourImages;
    }

    public void setTourImages(List<TourImage> tourImages) {
        this.tourImages = tourImages;
    }

    public List<TourDeparture> getTourDepartures() {
        return tourDepartures;
    }

    public void setTourDepartures(List<TourDeparture> tourDepartures) {
        this.tourDepartures = tourDepartures;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public Integer getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(Integer durationHours) {
        this.durationHours = durationHours;
    }

    @Override
    public String toString() {
        return "Tour{" + "id=" + id + ", supplier=" + supplier + ", location=" + location + ", title=" + title + ", description=" + description + ", inclusions=" + inclusions + ", exclusions=" + exclusions + ", recommendations=" + recommendations + ", restrictions=" + restrictions + ", meetingPointAddress=" + meetingPointAddress + ", meetingPointLatitud=" + meetingPointLatitud + ", meetingPointLongitud=" + meetingPointLongitud + ", finishPointAddress=" + finishPointAddress + ", finishPointLatitud=" + finishPointLatitud + ", finishPointLongitud=" + finishPointLongitud + ", approvalState=" + approvalState + ", isVisible=" + isVisible + ", creationDate=" + creationDate + ", tourStops=" + tourStops + ", tourImages=" + tourImages + ", tourDepartures=" + tourDepartures + ", totalPrice=" + totalPrice + ", durationHours=" + durationHours + '}';
    }

    

}
