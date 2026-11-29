package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tours_departures")
public class TourDeparture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "Tour is mandatory")
    @ManyToOne
    @JoinColumn(name = "tour_id", nullable = false)        
    private Tour tour;

    @NotNull(message = "Date is mandatory")
    private LocalDate date;

    @NotNull(message = "Start time is mandatory")
    private LocalDateTime startTime;

    @NotNull(message = "Price is mandatory")
    private BigDecimal price;
    
    @NotNull(message = "Quotas are mandatory")    
    @Min(0)
    @Max(20)
    private Integer quotas;
    
    @NotBlank(message = "Language is mandatory")
    @Size(max = 255)
    private String language;
    
    public enum DepartureState {
        DISPONIBLE,
        BLOQUEADO,
        AGOTADO
    }

    @NotNull(message = "Departure state is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DepartureState departureState;
    
    
    @OneToMany(mappedBy = "tourDeparture")
    private List<Booking> bookings = new ArrayList<>();


    public TourDeparture() {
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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public Integer getQuotas() {
        return quotas;
    }

    public void setQuotas(Integer quotas) {
        this.quotas = quotas;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public DepartureState getDepartureState() {
        return departureState;
    }

    public void setDepartureState(DepartureState departureState) {
        this.departureState = departureState;
    }          

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings;
    }

    @Override
    public String toString() {
        return "TourDeparture{" + "id=" + id + ", tour=" + tour + ", date=" + date + ", startTime=" + startTime + ", price=" + price + ", quotas=" + quotas + ", language=" + language + ", departureState=" + departureState + ", bookings=" + bookings + '}';
    }


    
}
