package com.example.demo.controllers;

import com.example.demo.dtos.CompraTourDTO.Confirmacion;
import com.example.demo.dtos.CompraTourDTO.Resultado;
import com.example.demo.dtos.CompraTourDTO.Salida;
import com.example.demo.services.CompraTourService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/tours/{tourId:\\d+}")
public class CompraTourController {
    private final CompraTourService compras;

    public CompraTourController(CompraTourService compras) {
        this.compras = compras;
    }

    @GetMapping("/salidas")
    public ResponseEntity<List<Salida>> salidas(@PathVariable Long tourId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(compras.consultarSalidas(tourId));
    }

    @PostMapping("/reservas")
    public ResponseEntity<Resultado> confirmar(@PathVariable Long tourId, @Valid @RequestBody Confirmacion solicitud,
                                              Principal usuario) {
        Resultado resultado = compras.confirmar(tourId, usuario.getName(), solicitud);
        return ResponseEntity.status(resultado.existente() ? HttpStatus.OK : HttpStatus.CREATED).body(resultado);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> mostrarError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).cacheControl(CacheControl.noStore()).body(error.getBody());
    }
}
