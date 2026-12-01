package com.example.demo.controllers;

import com.example.demo.configuration.SecurityConfiguration;
import com.example.demo.services.GeocodificacionService;
import com.example.demo.services.GeocodificacionService.Coincidencia;
import com.example.demo.services.ReferenciasGeocodificacion;
import com.example.demo.services.UserDetailsServiceImplementation;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GeocodificacionProveedorController.class)
@Import({SecurityConfiguration.class, ReferenciasGeocodificacion.class})
class GeocodificacionProveedorTests {
    private static final String RUTA = "/proveedor/tours/geocodificar";
    private static final String CONSULTA = "{\"direccion\":\"Plaza Mayor, Lima\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GeocodificacionService geocodificacion;

    @MockitoBean
    private UserDetailsServiceImplementation usuarios;

    @Test
    void devuelveLaDireccionYLasCoordenadasAlProveedor() throws Exception {
        when(geocodificacion.buscar("Plaza Mayor, Lima")).thenReturn(List.of(
                new Coincidencia("Plaza Mayor, Lima, Perú", new BigDecimal("-12.045"), new BigDecimal("-77.031"))));

        mvc.perform(post(RUTA).with(user("guia").roles("PROVEEDOR")).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(CONSULTA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].direccion").value("Plaza Mayor, Lima, Perú"))
                .andExpect(jsonPath("$[0].latitud").value(-12.045))
                .andExpect(jsonPath("$[0].longitud").value(-77.031))
                .andExpect(jsonPath("$[0].referencia").isNotEmpty());
    }

    @Test
    void rechazaDireccionesEnBlancoODemasiadoLargas() throws Exception {
        for (String direccion : List.of("   ", "a".repeat(256))) {
            mvc.perform(post(RUTA).with(user("guia").roles("PROVEEDOR")).with(csrf().asHeader())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"direccion\":\"" + direccion + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(geocodificacion);
    }

    @Test
    void requiereRolProveedorYTokenCsrf() throws Exception {
        mvc.perform(post(RUTA).with(user("viajero").roles("TURISTA")).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(CONSULTA))
                .andExpect(status().isForbidden());
        mvc.perform(post(RUTA).with(user("guia").roles("PROVEEDOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(CONSULTA))
                .andExpect(status().isForbidden());
        verifyNoInteractions(geocodificacion);
    }
}
