package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "Tour Departure is mandatory")
    @ManyToOne
    @JoinColumn(name = "tour_departure_id", nullable = false)
    private TourDeparture tourDeparture;
    
    @NotNull(message = "Tourist is mandatory")
    @ManyToOne
    @JoinColumn(name = "tourist_id", nullable = false)        
    private Tourist tourist;
    
    @NotNull(message = "Capacity are mandatory")    
    @Min(0)
    @Max(20)
    private Integer capacity;
    
    @NotNull(message = "Unit price is mandatory")
    private BigDecimal unitPrice;
    
    @NotNull(message = "Total price is mandatory")
    private BigDecimal totalPrice;
    
    @NotNull(message = "Booking date is mandatory")
    private LocalDateTime bookingDate;
    
    public enum BookingState {
        CONFIRMADA,
        FINALIZADA,
        CANCELADA
    }

    @NotNull(message = "Departure state is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingState bookingState;
        
    @OneToMany(mappedBy = "booking")
    private List<Message> messages = new ArrayList<>();
    

    public Booking() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TourDeparture getTourDeparture() {
        return tourDeparture;
    }

    public void setTourDeparture(TourDeparture tourDeparture) {
        this.tourDeparture = tourDeparture;
    }

    public Tourist getTourist() {
        return tourist;
    }

    public void setTourist(Tourist tourist) {
        this.tourist = tourist;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDateTime bookingDate) {
        this.bookingDate = bookingDate;
    }

    public BookingState getBookingState() {
        return bookingState;
    }

    public void setBookingState(BookingState bookingState) {
        this.bookingState = bookingState;
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void setMessages(List<Message> messages) {
        this.messages = messages;
    }

    @Override
    public String toString() {
        return "Booking{" + "id=" + id + ", tourDeparture=" + tourDeparture + ", tourist=" + tourist + ", capacity=" + capacity + ", unitPrice=" + unitPrice + ", totalPrice=" + totalPrice + ", bookingDate=" + bookingDate + ", bookingState=" + bookingState + ", messages=" + messages + '}';
    }
    
        
    
}
