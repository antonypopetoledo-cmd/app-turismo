package com.example.demo.controllers;

import com.example.demo.services.MisToursService;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MisToursController {
    private final MisToursService misTours;

    public MisToursController(MisToursService misTours) {
        this.misTours = misTours;
    }

    @GetMapping("/turista/mis-tours")
    public String consultar(Authentication autenticacion, @RequestParam(defaultValue = "proximos") String pestana,
                            Model modelo) {
        boolean historial = "historial".equals(pestana);
        var listado = misTours.consultar(autenticacion.getName(), historial);
        modelo.addAttribute("userName", listado.nombreTurista());
        modelo.addAttribute("reservas", listado.reservas());
        modelo.addAttribute("historial", historial);
        modelo.addAttribute("idiomaVista", Locale.forLanguageTag("es-PE"));
        return "turista/mis-tours";
    }
}
