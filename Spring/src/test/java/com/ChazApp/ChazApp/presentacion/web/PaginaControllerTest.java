package com.ChazApp.ChazApp.presentacion.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaginaController.class)
@DisplayName("Pruebas Web MVC - PaginaController")
class PaginaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET / renderiza la vista app con el intervalo de refresco y las secciones principales")
    void inicio_RenderizaAppHtml() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attributeExists("intervaloRefresco"))
                .andExpect(content().string(containsString("pantalla-inicio")))
                .andExpect(content().string(containsString("pantalla-comprador")))
                .andExpect(content().string(containsString("pantalla-vendedor")))
                .andExpect(content().string(containsString("/img/unal_logo.png")));
    }
}
