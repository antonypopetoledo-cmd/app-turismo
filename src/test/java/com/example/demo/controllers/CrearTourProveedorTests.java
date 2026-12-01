package com.example.demo.controllers;

import com.example.demo.configuration.SecurityConfiguration;
import com.example.demo.dtos.ResumenToursProveedorDTO;
import com.example.demo.models.Location;
import com.example.demo.repositories.LocationRepository;
import com.example.demo.services.TourService;
import com.example.demo.services.UserDetailsServiceImplementation;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.thymeleaf.autoconfigure.ThymeleafAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SupplierController.class)
@Import({SecurityConfiguration.class, ThymeleafAutoConfiguration.class})
class CrearTourProveedorTests {

    private static final String RUTA = "/proveedor/tours/crear";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TourService servicioTours;

    @MockitoBean
    private LocationRepository ubicaciones;

    @MockitoBean
    private UserDetailsServiceImplementation usuarios;

    @Test
    void proveedorPuedeAbrirElFormularioConUbicacionesDelRepositorio() throws Exception {
        Location ubicacion = new Location();
        ubicacion.setId(11L);
        ubicacion.setName("Cusco");
        ubicacion.setRegion("Cusco");
        ubicacion.setCountry("Perú");
        when(ubicaciones.findAll(Sort.by("name", "id"))).thenReturn(List.of(ubicacion));

        mvc.perform(get(RUTA).with(user("proveedor").roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("proveedor/crear-tour"))
                .andExpect(content().string(containsString("value=\"11\">Cusco, Cusco, Perú</option>")))
                .andExpect(content().string(containsString("Inclusiones")))
                .andExpect(content().string(containsString("data-campo=\"inclusiones\"")))
                .andExpect(content().string(containsString("Publicar tour")))
                .andExpect(content().string(containsString("action=\"" + RUTA + "\"")))
                .andExpect(content().string(containsString("Dom</span>")))
                .andExpect(content().string(containsString("/js/vendor/flatpickr/flatpickr.min.js")))
                .andExpect(content().string(containsString("/js/vendor/flatpickr/es.js")))
                .andExpect(content().string(containsString("/css/vendor/flatpickr/flatpickr.min.css")))
                .andExpect(content().string(containsString("<button type=\"button\" class=\"proveedor-etapa\" disabled>")));
    }

    @Test
    void elPrecioSoloSeSolicitaEnDisponibilidadYPrecio() throws Exception {
        mvc.perform(get(RUTA).with(user("proveedor").roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"precio-general\""))))
                .andExpect(content().string(containsString("id=\"precio-persona\" class=\"form-control\" type=\"number\" min=\"0\" step=\"0.01\" aria-describedby=\"moneda-persona\" required")));
    }

    @Test
    void elItinerarioMuestraSoloElNombrePorParadaYConservaLasDirecciones() throws Exception {
        mvc.perform(get(RUTA).with(user("proveedor").roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"agregar-parada\">")))
                .andExpect(content().string(containsString("Nombre de la parada")))
                .andExpect(content().string(containsString("id=\"direccion-encuentro\"")))
                .andExpect(content().string(containsString("id=\"direccion-final\"")))
                .andExpect(content().string(not(containsString("Lugar turístico"))))
                .andExpect(content().string(not(containsString("Duración de la parada"))))
                .andExpect(content().string(not(containsString("Describe las actividades"))));
    }

    @Test
    void visitanteYTuristaNoPuedenAbrirElFormulario() throws Exception {
        mvc.perform(get(RUTA))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get(RUTA).with(user("turista").roles("TURISTA")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(ubicaciones);
    }

    @Test
    void panelVacioMuestraElAccesoParaCrearElPrimerTour() throws Exception {
        when(servicioTours.getResumenToursProveedor("proveedor"))
                .thenReturn(new ResumenToursProveedorDTO(List.of(), 0, 0, 0, 0));

        mvc.perform(get("/proveedor/tours").with(user("proveedor").roles("PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + RUTA + "\"")))
                .andExpect(content().string(containsString("Crear mi primer tour")));
    }
}
