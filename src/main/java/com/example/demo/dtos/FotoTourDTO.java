package com.example.demo.dtos;

import com.example.demo.models.TourImage;

public record FotoTourDTO(Long tourId, Long id, String name, String url, Boolean portada) {
    public String getUrl() {
        return TourImage.resolverUrl(id, url);
    }

    public String getName() {
        return name;
    }
}
