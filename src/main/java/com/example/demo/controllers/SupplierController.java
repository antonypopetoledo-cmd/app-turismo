package com.example.demo.controllers;

import com.example.demo.dtos.RegisterTourDTO;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.services.PublicacionTourInvalida;
import com.example.demo.services.TourService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.support.RequestContextUtils;

@Controller
@RequestMapping("/proveedor")
public class SupplierController {

    private final TourService tourService;
    private final LocationRepository ubicaciones;

    public SupplierController(TourService tourService, LocationRepository ubicaciones) {
        this.tourService = tourService;
        this.ubicaciones = ubicaciones;
    }

    @GetMapping("/tours")
    public String gestionarTours(Authentication autenticacion, Model modelo) {
        modelo.addAttribute("resumen", this.tourService.getResumenToursProveedor(autenticacion.getName()));
        return "proveedor/gestionar-tours";
    }

    @GetMapping("/tours/crear")
    public String crearTour(Model modelo) {
        Sort orden = Sort.by("name", "id");
        modelo.addAttribute("ubicaciones", ubicaciones.findAll(orden));
        modelo.addAttribute("fechaMinima", LocalDate.now());
        return "proveedor/crear-tour";
    }

    @PostMapping(path = "/tours/crear", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> publicarTour(@Valid @RequestPart("tour") RegisterTourDTO datos, BindingResult validacion,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
            Authentication autenticacion, HttpServletRequest solicitud, HttpServletResponse respuesta) {
        if (validacion.hasErrors()) {
            var errores = validacion.getFieldErrors().stream()
                    .map(error -> new ErrorPublicacion(error.getField(), mensajeValidacion(error.getCode())))
                    .distinct().toList();
            return ResponseEntity.badRequest().body(Map.of("errores", errores));
        }
        tourService.publicarTour(autenticacion.getName(), datos, fotos == null ? List.of() : fotos);
        String destino = solicitud.getContextPath() + "/proveedor/tours";
        RequestContextUtils.getOutputFlashMap(solicitud).put("tourPublicado", "El tour se publicó correctamente.");
        RequestContextUtils.saveOutputFlashMap(destino, solicitud, respuesta);
        return ResponseEntity.created(URI.create(destino)).build();
    }

    @ExceptionHandler(PublicacionTourInvalida.class)
    public ResponseEntity<?> publicacionInvalida(PublicacionTourInvalida error) {
        return ResponseEntity.status(error.getEstado())
                .body(Map.of("errores", List.of(new ErrorPublicacion(error.getCampo(), error.getMessage()))));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestPartException.class})
    public ResponseEntity<?> solicitudInvalida() {
        return ResponseEntity.badRequest().body(Map.of("errores", List.of(
                new ErrorPublicacion("formulario", "No se pudieron leer los datos. Revisa el formulario e inténtalo de nuevo."))));
    }

    private String mensajeValidacion(String codigo) {
        return switch (codigo == null ? "" : codigo) {
            case "NotNull", "NotBlank", "NotEmpty" -> "Completa este campo.";
            case "Size" -> "Supera la longitud o cantidad permitida.";
            case "Digits" -> "Ingresa un precio con hasta dos decimales.";
            default -> "El valor está fuera del rango permitido.";
        };
    }

    public record ErrorPublicacion(String campo, String mensaje) {}
}
