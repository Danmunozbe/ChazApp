package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.MenuChaza;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza.CategoriaMenu;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza.ProductoMenu;
import com.ChazApp.ChazApp.negocio.servicio.MenuService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ChazaApiController.class)
@AutoConfigureMockMvc(addFilters = false)
class ChazaApiControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private MenuService menuService;

    @Test
    void getMenuRetornaVistaJsonDeLaChaza() throws Exception {
        var menu = new MenuChaza(1L, "Burritos UNAL", "Burritos al momento", "Campus",
                "/img/burritos_banner.jpg", List.of(new CategoriaMenu(1L, "Burritos", List.of(
                new ProductoMenu(10L, "Burrito de lomo", "Con frijoles", 11000, true, null)))));
        when(menuService.obtenerMenu(1L)).thenReturn(menu);

        mockMvc.perform(get("/api/chazas/1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chazaId").value(1))
                .andExpect(jsonPath("$.categorias[0].productos[0].nombre").value("Burrito de lomo"))
                .andExpect(jsonPath("$.categorias[0].productos[0].precio").value(11000));
    }
}
