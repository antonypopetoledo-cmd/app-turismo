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
import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import com.example.demo.repositories.SupplierRepository;
import com.example.demo.services.UserService;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.example.demo.services.IntegracionPanelProveedorPostgresTests$RegistroSql"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional(readOnly = true)
class IntegracionPanelProveedorPostgresTests {

    @Autowired
    private SupplierRepository proveedorRepo;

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
        List<Supplier> proveedores = this.proveedorRepo.findAll();
        assertFalse(proveedores.isEmpty(), "La base debe tener al menos un proveedor para esta integración");

        for (Supplier proveedor : proveedores) {
            String correo = proveedor.getUser().getEmail();
            ResumenToursProveedorDTO resumen = this.servicioTours.getResumenToursProveedor(correo);
            List<Long> idsToursDelProveedor = proveedor.getTours().stream()
                    .map(Tour::getId)
                    .toList();

            assertEquals(idsToursDelProveedor.size(), resumen.getTotalTours());
            assertTrue(resumen.getTours().stream()
                    .allMatch(tour -> idsToursDelProveedor.contains(tour.getId())));
        }
    }

    @Test
    void catalogoPublicoYDetalleContinuanConsultandoPostgres() {
        List<TourCardDTO> toursPublicos = this.servicioTours
                .getCatalogTours(PageRequest.of(0, 20)).getContent();

        assertFalse(toursPublicos.isEmpty(), "La base debe contener tours públicos aprobados y visibles");
        Tour tour = this.servicioTours.getTourDetail(toursPublicos.get(0).getId());

        assertNotNull(tour);
        assertEquals(Tour.ApprovalState.APROBADO, tour.getApprovalState());
        assertTrue(Boolean.TRUE.equals(tour.getIsVisible()));
    }

    @Test
    void panelYCatalogoRenderizanSusVistasYDetalleEntregaSuModelo() throws Exception {
        Supplier proveedor = this.proveedorRepo.findAll().get(0);
        String correo = proveedor.getUser().getEmail();
        TourCardDTO tarjeta = this.servicioTours.getResumenToursProveedor(correo).getTours().get(0);
        Long idTour = tarjeta.getId();

        this.mvc.perform(get("/proveedor/tours").with(user(correo).roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("proveedor/gestionar-tours"))
                .andExpect(model().attributeExists("resumen"))
                .andExpect(content().string(containsString(tarjeta.getTitle())));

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
    @Transactional
    void guardaFotografiaByteaYSirveAmbosOrigenesSinLeerBinariosEnLasVistas() throws Exception {
        Long idTour = jdbc.queryForObject("""
                select t.id from tours t where t.is_visible and t.approval_state = 'APROBADO'
                  and not exists (select 1 from tours_images f where f.tour_id = t.id)
                order by t.id limit 1
                """, Long.class);
        Tour tour = servicioTours.getTourDetail(idTour);
        String correo = tour.getSupplier().getUser().getEmail();
        byte[] png = AlmacenamientoFotosTourServiceTests.imagen("png", 10, 10);
        almacenamientoFotos.guardarParaTourNuevo(tour,
                List.of(new MockMultipartFile("fotos", "portada.png", "image/png", png)), 0);
        Long idFoto = jdbc.queryForObject("select id from tours_images where tour_id = ?", Long.class, idTour);
        String urlGuardada = "/tours/fotos/" + idFoto;
        String urlExterna = "https://example.org/vaotrip-foto.jpg";
        jdbc.update("""
                insert into tours_images (id, tour_id, name, url, display_order, is_portrait)
                values (9223372036854775807, ?, 'Foto externa', ?, 1, false)
                """, idTour, urlExterna);

        assertEquals(png.length, jdbc.queryForObject("select octet_length(image_data) from tours_images where id = ?",
                Integer.class, idFoto));
        List<String> consultas = new ArrayList<>();
        RegistroSql.consultas.set(consultas);
        try {
            mvc.perform(get("/proveedor/tours").with(user(correo).roles("PROVEEDOR")))
                    .andExpect(status().isOk()).andExpect(content().string(containsString(urlGuardada)));
            mvc.perform(get("/destinos")).andExpect(status().isOk())
                    .andExpect(content().string(containsString(urlGuardada)));
            assertTrue(consultas.stream().anyMatch(sql -> sql.contains("tours_images")));
            assertFalse(consultas.stream().anyMatch(sql -> sql.contains("image_data")));
        } finally {
            RegistroSql.consultas.remove();
        }
        mvc.perform(get("/tours/{id}", idTour)).andExpect(status().isOk())
                .andExpect(content().string(containsString(urlGuardada)))
                .andExpect(content().string(containsString(urlExterna)));

        mvc.perform(get(urlGuardada)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));
        mvc.perform(get("/tours/fotos/0")).andExpect(status().isNotFound());
        mvc.perform(get("/tours/fotos/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
        jdbc.update("update tours set is_visible = false where id = ?", idTour);
        mvc.perform(get(urlGuardada)).andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user("otro@vaotrip.test").roles("PROVEEDOR")))
                .andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user(correo).roles("TURISTA"))).andExpect(status().isNotFound());
        mvc.perform(get(urlGuardada).with(user(correo).roles("PROVEEDOR")))
                .andExpect(status().isOk()).andExpect(content().bytes(png));
    }

    public static class RegistroSql implements StatementInspector {
        private static final ThreadLocal<List<String>> consultas = new ThreadLocal<>();

        @Override
        public String inspect(String sql) {
            var registro = consultas.get();
            if (registro != null) registro.add(sql);
            return sql;
        }
    }
}
