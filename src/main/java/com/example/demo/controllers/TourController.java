package com.example.demo.controllers;

import com.example.demo.models.Tour;
import com.example.demo.models.TourImage;
import com.example.demo.models.User;
import com.example.demo.services.TourService;
import com.example.demo.services.UserService;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class TourController {

    private final UserService userService;
    private final TourService tourService;

    public TourController(UserService userService, TourService tourService) {
        this.userService = userService;
        this.tourService = tourService;
    }

    private void addUserData(Authentication auth, Model model) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            User user = this.userService.getByEmail(auth.getName());
            model.addAttribute("userName", user.getFirstname());
        }
    }

    @GetMapping("/tours/{id:\\d+}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {

        this.addUserData(auth, model);

        Tour tour = this.tourService.getTourDetail(id);

        // Imágenes ordenadas por su campo "displayOrder"
        List<TourImage> images = tour.getTourImages().stream()
                .sorted(Comparator.comparing(TourImage::getDisplayOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        // Mapa de OpenStreetMap centrado en el punto de encuentro (no requiere API key)
        BigDecimal lat = tour.getMeetingPointLatitud();
        BigDecimal lng = tour.getMeetingPointLongitud();
        BigDecimal delta = new BigDecimal("0.005");

        String mapUrl = "https://www.openstreetmap.org/export/embed.html?bbox="
                + lng.subtract(delta).toPlainString() + ","
                + lat.subtract(delta).toPlainString() + ","
                + lng.add(delta).toPlainString() + ","
                + lat.add(delta).toPlainString()
                + "&layer=mapnik&marker=" + lat.toPlainString() + "," + lng.toPlainString();

        model.addAttribute("tour", tour);
        model.addAttribute("images", images);
        model.addAttribute("mapUrl", mapUrl);

        return "tour-detalle";
    }
}