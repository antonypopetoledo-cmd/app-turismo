package com.example.demo.controllers;

import com.example.demo.models.Tour;
import com.example.demo.models.User;
import com.example.demo.services.AlmacenamientoFotosTourService;
import com.example.demo.services.TourService;
import com.example.demo.services.UserService;
import java.math.BigDecimal;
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
    private final AlmacenamientoFotosTourService almacenamientoFotos;

    public TourController(UserService userService, TourService tourService, AlmacenamientoFotosTourService almacenamientoFotos) {
        this.userService = userService;
        this.tourService = tourService;
        this.almacenamientoFotos = almacenamientoFotos;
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

        var images = almacenamientoFotos.listarMetadatos(List.of(id));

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
