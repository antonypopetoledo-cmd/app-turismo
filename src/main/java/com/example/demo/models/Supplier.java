package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    public enum SupplierType {
        EMPRESA,
        INDEPENDIENTE,
        ONG
    }

    @NotNull(message = "Supplier type is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SupplierType type;

    @Size(max = 255)
    private String brand; // se utiliza para empresas y ONG

    @Size(max = 50)
    private String guideIdentifier; // se utiliza para guía independiente
        
    private String documentNumber;

    @NotBlank
    @Size(max = 11)
    private String ruc;

    @NotBlank
    @Column(nullable = false)
    private String country;

    @NotBlank
    @Column(nullable = false)
    private String phone;

    @NotBlank
    @Column(nullable = false)
    private String businessUrl;

   
    @OneToMany(mappedBy = "supplier")
    private List<Tour> tours = new ArrayList<>();

    

    public Supplier() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public SupplierType getType() {
        return type;
    }

    public void setType(SupplierType type) {
        this.type = type;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getGuideIdentifier() {
        return guideIdentifier;
    }

    public void setGuideIdentifier(String guideIdentifier) {
        this.guideIdentifier = guideIdentifier;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public void setDocumentNumber(String documentNumber) {
        this.documentNumber = documentNumber;
    }

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getBusinessUrl() {
        return businessUrl;
    }

    public void setBusinessUrl(String businessUrl) {
        this.businessUrl = businessUrl;
    }

    public List<Tour> getTours() {
        return tours;
    }

    public void setTours(List<Tour> tours) {
        this.tours = tours;
    }

    @Override
    public String toString() {
        return "Supplier{" + "id=" + id + ", user=" + user + ", type=" + type + ", brand=" + brand + ", guideIdentifier=" + guideIdentifier + ", documentNumber=" + documentNumber + ", ruc=" + ruc + ", country=" + country + ", phone=" + phone + ", businessUrl=" + businessUrl + ", tours=" + tours + '}';
    }

    

         

}
