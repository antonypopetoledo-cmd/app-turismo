package com.example.demo.repositories;

import com.example.demo.models.TourStop;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TourStopRepository  extends JpaRepository<TourStop, Long> {
    
}
