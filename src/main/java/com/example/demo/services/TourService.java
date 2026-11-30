package com.example.demo.services;

import com.example.demo.dtos.TourCardDTO;
import com.example.demo.models.Tour;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.repositories.SupplierRepository;
import com.example.demo.repositories.TourRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TourService {
    
    private final TourRepository tourRepo;
    private final SupplierRepository supplierRepo;
    private final LocationRepository locationRepo;

    public TourService(TourRepository tourRepo, SupplierRepository supplierRepo, LocationRepository locationRepo) {
        this.tourRepo = tourRepo;
        this.supplierRepo = supplierRepo;
        this.locationRepo = locationRepo;
    }
    
    public Page<TourCardDTO> getCatalogTours(Pageable pageable) {
        Page<Tour> toursPage = this.tourRepo.findByApprovalStateAndIsVisibleTrue(Tour.ApprovalState.APROBADO, pageable);
        return toursPage.map(tour -> TourCardDTO.fromEntity(tour));
    }

        @Transactional(readOnly = true)
    public Tour getTourDetail(Long id) {
        Tour tour = this.tourRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour no encontrado"));

        // Las colecciones son LAZY: se cargan aquí, dentro de la transacción
        Hibernate.initialize(tour.getSupplier());
        Hibernate.initialize(tour.getLocation());
        Hibernate.initialize(tour.getInclusions());
        Hibernate.initialize(tour.getExclusions());
        Hibernate.initialize(tour.getRecommendations());
        Hibernate.initialize(tour.getRestrictions());
        Hibernate.initialize(tour.getTourImages());

        return tour;
    }
    
    /*
    public Tour createTour(RegisterTourDTO dto, Long supplierId) {
        
        Supplier supplier;
        
        Location location = this.locationRepo(dto)
    }
    
    public Tour getById(Long id) {
        return this.tourRepo.findById(id).orElse(null);
    }
    
    public Page<Tour> getAll(Pageable pageable) {
        return this.tourRepo.findAll(pageable);
    }
    
    
    public Page<TourCardDTO> getAllCards(Pageable pageable) {
        return this.tourRepo.findAll(pageable)
                .map(tour -> TourCardDTO.fromEntity(tour));
    }
    
    public Page<TourCardDTO> getAllCards(Pageable pageable) {
        return this.tourRepo.findAllCards(pageable);
    }
    */
}
