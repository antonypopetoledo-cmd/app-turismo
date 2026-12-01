package com.example.demo.services;

import com.example.demo.dtos.FotoTourDTO;
import com.example.demo.models.Tour;
import com.example.demo.models.TourImage;
import com.example.demo.repositories.TourImageRepository;
import com.example.demo.repositories.TourImageRepository.Contenido;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlmacenamientoFotosTourService {
    private static final int MAXIMO_FOTOS = 5;
    private static final int MAXIMO_BYTES = 2 * 1024 * 1024;
    private static final int MAXIMO_LADO = 6000;
    private static final long MAXIMO_PIXELES = 24_000_000;

    private final TourImageRepository fotos;

    public AlmacenamientoFotosTourService(TourImageRepository fotos) {
        this.fotos = fotos;
    }

    public List<FotoTourDTO> listarMetadatos(Collection<Long> idsTours) {
        return idsTours.isEmpty() ? List.of() : fotos.buscarMetadatos(idsTours);
    }

    public Contenido recuperar(Long idFoto, String correoPropietario) {
        return fotos.buscarContenido(idFoto, Tour.ApprovalState.APROBADO, correoPropietario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fotografía no encontrada"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void guardarParaTourNuevo(Tour tour, List<MultipartFile> archivos, Integer indicePortada) {
        if (archivos.size() > MAXIMO_FOTOS) throw invalida("Se admiten como máximo 5 fotografías por tour.");
        int portada = resolverPortada(indicePortada, archivos.size());
        if (archivos.isEmpty()) return;
        if (tour.getId() == null || fotos.existsByTour_Id(tour.getId())) {
            throw new IllegalStateException("Se requiere un tour recién insertado y sin fotografías.");
        }

        List<TourImage> fotografias = new ArrayList<>(archivos.size());
        for (int indice = 0; indice < archivos.size(); indice++) {
            fotografias.add(preparar(tour, archivos.get(indice), indice, indice == portada));
        }
        fotos.saveAll(fotografias);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void actualizarGaleria(Tour tour, List<Long> orden, List<MultipartFile> archivos, Integer indicePortada) {
        Long tourId = tour.getId();
        var existentes = listarMetadatos(List.of(tourId)).stream().map(FotoTourDTO::id).collect(Collectors.toSet());
        var conservadas = new HashSet<Long>();
        for (Long id : orden) {
            if (id != null && (!existentes.contains(id) || !conservadas.add(id))) {
                throw invalida("Hay fotografías que no pertenecen al tour o están repetidas.");
            }
        }
        if (orden.stream().filter(Objects::isNull).count() != archivos.size()) {
            throw invalida("Las fotos nuevas no coinciden con la galería enviada.");
        }
        if (orden.size() > MAXIMO_FOTOS && !archivos.isEmpty()) {
            throw invalida("Para agregar fotos, deja un máximo de 5 fotografías en la galería.");
        }
        int portada = resolverPortada(indicePortada, orden.size());
        var nuevas = new ArrayList<TourImage>();
        for (int indice = 0; indice < orden.size(); indice++) {
            Long id = orden.get(indice);
            if (id == null) nuevas.add(preparar(tour, archivos.get(nuevas.size()), indice, indice == portada));
            else fotos.actualizarOrden(tourId, id, indice, indice == portada);
        }
        existentes.removeAll(conservadas);
        if (!existentes.isEmpty()) fotos.eliminarSeleccion(tourId, existentes);
        fotos.saveAll(nuevas);
    }

    private int resolverPortada(Integer indice, int cantidad) {
        if (indice != null && (indice < 0 || indice >= cantidad)) {
            throw invalida("La portada debe ser una de las fotografías seleccionadas.");
        }
        return indice == null ? 0 : indice;
    }

    private TourImage preparar(Tour tour, MultipartFile archivo, int orden, boolean portada) {
        String nombre = archivo.getOriginalFilename();
        if (nombre == null || nombre.isBlank() || nombre.length() > 255) {
            throw invalida("El nombre de la fotografía debe tener entre 1 y 255 caracteres.");
        }
        if (archivo.isEmpty()) throw invalida("La fotografía no puede estar vacía.");
        if (archivo.getSize() > MAXIMO_BYTES) throw demasiadoGrande();

        try (var entrada = archivo.getInputStream()) {
            byte[] datos = entrada.readNBytes(MAXIMO_BYTES + 1);
            if (datos.length > MAXIMO_BYTES) throw demasiadoGrande();

            TourImage foto = new TourImage();
            foto.setTour(tour);
            foto.setName(nombre);
            foto.setDisplayOrder(orden);
            foto.setIsPortrait(portada);
            foto.setContentType(validarContenido(datos));
            foto.setImageData(datos);
            return foto;
        } catch (IOException error) {
            throw invalida("No se pudo leer la fotografía.");
        }
    }

    private String validarContenido(byte[] datos) throws IOException {
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(datos))) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw invalida("Solo se admiten fotografías JPG y PNG válidas.");
            var lector = lectores.next();
            try {
                String tipo = switch (lector.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg" -> "image/jpeg";
                    case "png" -> "image/png";
                    default -> throw invalida("Solo se admiten fotografías JPG y PNG válidas.");
                };
                lector.setInput(entrada, true, true);
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if (ancho <= 0 || alto <= 0 || ancho > MAXIMO_LADO || alto > MAXIMO_LADO
                        || (long) ancho * alto > MAXIMO_PIXELES) {
                    throw invalida("La fotografía no puede superar 6000 píxeles por lado ni 24 megapíxeles.");
                }
                lector.addIIOReadWarningListener((origen, aviso) -> {
                    throw invalida("El contenido de la fotografía está dañado.");
                });
                lector.read(0).flush();
                return tipo;
            } finally {
                lector.dispose();
            }
        }
    }

    private ResponseStatusException invalida(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }

    private ResponseStatusException demasiadoGrande() {
        return new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "La fotografía supera los 2 MB.");
    }
}
