package com.example.demo.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.example.demo.dtos.ResumenToursProveedorDTO;
import com.example.demo.dtos.TourCardDTO;
import com.example.demo.controllers.TourController;
import com.example.demo.models.Tour;
import com.example.demo.pruebas.DatosPrueba;
import com.example.demo.pruebas.PruebaPostgres;
import com.example.demo.pruebas.RegistroSql;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.transaction.annotation.Transactional;

@PruebaPostgres
@Transactional
class IntegracionPanelProveedorPostgresTests {

    @Autowired
    private DatosPrueba datos;

    @Autowired
    private TourService servicioTours;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService servicioUsuarios;

    @Autowired
    private AlmacenamientoFotosTourService almacenamientoFotos;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void resumenIncluyeExclusivamenteDatosDelProveedorAutenticado() {
        var primero = datos.crearProveedor();
        var segundo = datos.crearProveedor();
        Long ubicacion = datos.crearUbicacion();
        Long tourPrimero = datos.crearTour(primero.id(), ubicacion, "Tour del primer proveedor");
        Long tourSegundo = datos.crearTour(segundo.id(), ubicacion, "Tour del segundo proveedor");

        verificarResumen(primero.correo(), tourPrimero);
        verificarResumen(segundo.correo(), tourSegundo);
    }

    private void verificarResumen(String correo, Long idTour) {
        ResumenToursProveedorDTO resumen = servicioTours.getResumenToursProveedor(correo);
        assertEquals(1, resumen.getTotalTours());
        assertEquals(List.of(idTour), resumen.getTours().stream().map(TourCardDTO::getId).toList());
    }

    @Test
    void catalogoPublicoYDetalleContinuanConsultandoPostgres() {
        Long idTour = datos.crearTour(datos.crearProveedor().id(), datos.crearUbicacion(), "Tour público");
        List<TourCardDTO> toursPublicos = this.servicioTours
                .getCatalogTours(PageRequest.of(0, 20)).getContent();

        assertEquals(List.of(idTour), toursPublicos.stream().map(TourCardDTO::getId).toList());
        Tour tour = this.servicioTours.getTourDetail(idTour);

        assertNotNull(tour);
        assertEquals(Tour.ApprovalState.APROBADO, tour.getApprovalState());
        assertTrue(Boolean.TRUE.equals(tour.getIsVisible()));
    }

    @Test
    void panelYCatalogoRenderizanSusVistasYDetalleEntregaSuModelo() throws Exception {
        var proveedor = datos.crearProveedor();
        String correo = proveedor.correo();
        String titulo = "Tour del panel de prueba";
        Long idTour = datos.crearTour(proveedor.id(), datos.crearUbicacion(), titulo);

        this.mvc.perform(get("/proveedor/tours").with(user(correo).roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("proveedor/gestionar-tours"))
                .andExpect(model().attributeExists("resumen"))
                .andExpect(content().string(containsString(titulo)));

        this.mvc.perform(get("/destinos"))
                .andExpect(status().isOk())
                .andExpect(view().name("destinos"))
                .andExpect(model().attributeExists("tours"));

        ExtendedModelMap modeloDetalle = new ExtendedModelMap();
        TourController controladorDetalle = new TourController(this.servicioUsuarios, this.servicioTours, almacenamientoFotos);
        String vistaDetalle = controladorDetalle.detalle(idTour, null, modeloDetalle);

        assertEquals("tour-detalle", vistaDetalle);
        assertTrue(modeloDetalle.containsAttribute("tour"));
        assertTrue(modeloDetalle.containsAttribute("images"));
        assertTrue(modeloDetalle.containsAttribute("mapUrl"));
    }

    @Test
    void guardaFotografiaByteaYSirveAmbosOrigenesSinLeerBinariosEnLasVistas() throws Exception {
        var proveedor = datos.crearProveedor();
        var otroProveedor = datos.crearProveedor();
        Long idTour = datos.crearTour(proveedor.id(), datos.crearUbicacion(), "Tour con fotografías");
        Tour tour = servicioTours.getTourDetail(idTour);
        String correo = proveedor.correo();
        byte[] png = AlmacenamientoFotosTourServiceTests.imagen("png", 10, 10);
        almacenamientoFotos.guardarParaTourNuevo(tour,
                List.of(new MockMultipartFile("fotos", "portada.png", "image/png", png)), 0);
        Long idFoto = jdbc.queryForObject("select id from tours_images where tour_id = ?", Long.class, idTour);
        String urlGuardada = "/tours/fotos/" + idFoto;
        String urlExterna = "https://example.org/vaotrip-foto.jpg";
        Long idFotoExterna = jdbc.queryForObject("""
                insert into tours_images (tour_id, name, url, display_order, is_portrait)
                values (?, 'Foto externa', ?, 1, false) returning id
                """, Long.class, idTour, urlExterna);

        assertEquals(png.length, jdbc.queryForObject("select octet_length(image_data) from tours_images where id = ?",
                Integer.class, idFoto));
        List<String> consultas = new ArrayList<>();
        RegistroSql.iniciar(consultas);
        try {
            mvc.perform(get("/proveedor/tours").with(user(correo).roles("PROVEEDOR")))
                    .andExpect(status().isOk()).andExpect(content().string(containsString(urlGuardada)));
            mvc.perform(get("/destinos")).andExpect(status().isOk())
                    .andExpect(content().string(containsString(urlGuardada)));
            assertTrue(consultas.stream().anyMatch(sql -> sql.contains("tours_images")));
            assertFalse(consultas.stream().anyMatch(sql -> sql.contains("image_data")));
        } finally {
            RegistroSql.terminar();
        }
        mvc.perform(get("/tours/{id}", idTour)).andExpect(status().isOk())
                .andExpect(content().string(containsString(urlGuardada)))
                .andExpect(content().string(containsString(urlExterna)));

        mvc.perform(get(urlGuardada)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));
        mvc.perform(get("/tours/fotos/0")).andExpect(status().isNotFound());
        mvc.perform(get("/tours/fotos/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
        mvc.perform(get("/tours/fotos/{id}", idFotoExterna)).andExpect(status().isNotFound());
        jdbc.update("update tours set is_visible = false where id = ?", idTour);
        mvc.perform(get(urlGuardada)).andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user(otroProveedor.correo()).roles("PROVEEDOR")))
                .andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user(correo).roles("TURISTA"))).andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user(correo).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().bytes(png));
    }

}
