package com.example.demo.controllers;

import com.example.demo.services.AlmacenamientoFotosTourService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FotosTourController {
    private final AlmacenamientoFotosTourService almacenamiento;

    public FotosTourController(AlmacenamientoFotosTourService almacenamiento) {
        this.almacenamiento = almacenamiento;
    }

    @GetMapping("/tours/fotos/{id:\\d+}")
    public ResponseEntity<byte[]> recuperar(@PathVariable Long id, Authentication autenticacion) {
        boolean proveedor = autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_PROVEEDOR"));
        var foto = almacenamiento.recuperar(id, proveedor ? autenticacion.getName() : null);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .cacheControl(CacheControl.noStore())
                .body(foto.getDatos());
    }
}
