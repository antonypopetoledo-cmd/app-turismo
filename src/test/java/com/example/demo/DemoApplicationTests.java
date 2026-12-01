package com.example.demo;

import org.junit.jupiter.api.Test;
import com.example.demo.pruebas.PruebaPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@PruebaPostgres
class DemoApplicationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    @Test
    void arrancaConCatalogoSinProveedores() throws Exception {
        assertEquals(0, jdbc.queryForObject("select count(*) from suppliers", Integer.class));
        mvc.perform(get("/destinos")).andExpect(status().isOk());
        mvc.perform(get("/registro")).andExpect(status().isOk());
    }
}
