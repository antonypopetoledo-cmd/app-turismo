package com.example.demo.controllers;

import com.example.demo.services.GeocodificacionService;
import com.example.demo.services.ReferenciasGeocodificacion;
import com.example.demo.services.ReferenciasGeocodificacion.Resultado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GeocodificacionProveedorController {
    private final GeocodificacionService geocodificacion;
    private final ReferenciasGeocodificacion referencias;

    public GeocodificacionProveedorController(GeocodificacionService geocodificacion,
                                               ReferenciasGeocodificacion referencias) {
        this.geocodificacion = geocodificacion;
        this.referencias = referencias;
    }

    @PostMapping("/proveedor/tours/geocodificar")
    public List<Resultado> verificar(@Valid @RequestBody Consulta consulta, Authentication autenticacion) {
        return referencias.emitir(autenticacion.getName(), consulta.direccion(), geocodificacion.buscar(consulta.direccion()));
    }

    public record Consulta(@NotBlank @Size(max = 255) String direccion) {}
}
