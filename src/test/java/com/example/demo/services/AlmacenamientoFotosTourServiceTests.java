package com.example.demo.services;

import com.example.demo.models.Tour;
import com.example.demo.models.TourImage;
import com.example.demo.repositories.TourImageRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class AlmacenamientoFotosTourServiceTests {
    @Mock
    private TourImageRepository repositorio;

    @InjectMocks
    private AlmacenamientoFotosTourService servicio;

    @Captor
    private ArgumentCaptor<Iterable<TourImage>> guardadas;

    private final Tour tour = new Tour();

    @BeforeEach
    void prepararTour() {
        tour.setId(42L);
    }

    @Test
    void detectaElFormatoRealYConservaOrdenYPortada() throws IOException {
        byte[] png = imagen("png", 10, 10);
        byte[] jpeg = imagen("jpeg", 10, 10);
        servicio.guardarParaTourNuevo(tour, List.of(archivo(png), archivo(jpeg)), 1);

        verify(repositorio).saveAll(guardadas.capture());
        assertThat(guardadas.getValue()).satisfiesExactly(
                foto -> {
                    assertThat(foto.getImageData()).isEqualTo(png);
                    assertThat(foto.getContentType()).isEqualTo("image/png");
                    assertThat(foto.getDisplayOrder()).isZero();
                    assertThat(foto.getIsPortrait()).isFalse();
                },
                foto -> {
                    assertThat(foto.getImageData()).isEqualTo(jpeg);
                    assertThat(foto.getContentType()).isEqualTo("image/jpeg");
                    assertThat(foto.getDisplayOrder()).isEqualTo(1);
                    assertThat(foto.getIsPortrait()).isTrue();
                });
    }

    @Test
    void rechazaSeisFotosYUnaPortadaFueraDeRango() {
        assertThatThrownBy(() -> servicio.guardarParaTourNuevo(tour,
                Collections.nCopies(6, archivo(new byte[0])), null)).hasMessageContaining("5 fotografías");
        assertThatThrownBy(() -> servicio.guardarParaTourNuevo(tour, List.of(archivo(new byte[0])), 1))
                .hasMessageContaining("portada");
        verifyNoInteractions(repositorio);
    }

    @Test
    void rechazaMasDeDosMegabytes() {
        assertThatThrownBy(() -> servicio.guardarParaTourNuevo(tour, List.of(archivo(new byte[2_097_153])), null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE));
        verificarQueNoGuardo();
    }

    @Test
    void rechazaContenidoFalsoVacioOTruncadoSinGuardarLasFotosValidasDelLote() throws IOException {
        byte[] png = imagen("png", 10, 10);
        for (byte[] datos : List.of(new byte[0], "no es una foto".getBytes(), Arrays.copyOf(png, 30))) {
            assertThatThrownBy(() -> servicio.guardarParaTourNuevo(tour, List.of(archivo(png), archivo(datos)), null))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
        verify(repositorio, org.mockito.Mockito.times(3)).existsByTour_Id(tour.getId());
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    void rechazaDimensionesYNumeroDePixelesExcesivos() throws IOException {
        for (byte[] datos : List.of(imagen("png", 6001, 1), imagen("png", 5000, 5000))) {
            assertThatThrownBy(() -> servicio.guardarParaTourNuevo(tour, List.of(archivo(datos)), null))
                    .hasMessageContaining("24 megapíxeles");
        }
        verify(repositorio, org.mockito.Mockito.times(2)).existsByTour_Id(tour.getId());
        verifyNoMoreInteractions(repositorio);
    }

    private void verificarQueNoGuardo() {
        verify(repositorio).existsByTour_Id(tour.getId());
        verifyNoMoreInteractions(repositorio);
    }

    private MultipartFile archivo(byte[] contenido) {
        return new MockMultipartFile("fotos", "foto.jpg", "image/jpeg", contenido);
    }

    static byte[] imagen(String formato, int ancho, int alto) throws IOException {
        var imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_BYTE_GRAY);
        var salida = new ByteArrayOutputStream();
        assertThat(ImageIO.write(imagen, formato, salida)).isTrue();
        return salida.toByteArray();
    }
}
