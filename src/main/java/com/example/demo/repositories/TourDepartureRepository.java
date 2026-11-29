package com.example.demo.repositories;

import com.example.demo.models.TourDeparture;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TourDepartureRepository extends JpaRepository<TourDeparture, Long> {
    
}
