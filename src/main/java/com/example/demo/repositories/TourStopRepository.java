package com.example.demo.repositories;

import com.example.demo.models.TourStop;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TourStopRepository  extends JpaRepository<TourStop, Long> {
    List<TourStop> findByTour_IdOrderByDisplayOrderAscIdAsc(Long tourId);
}
