package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.ChazaResumen;
import com.ChazApp.ChazApp.negocio.dto.ColaChaza;
import com.ChazApp.ChazApp.negocio.dto.DisponibilidadProducto;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza.CategoriaMenu;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza.ProductoMenu;
import com.ChazApp.ChazApp.negocio.dto.PedidoCola;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.negocio.servicio.ColaService;
import com.ChazApp.ChazApp.negocio.servicio.DisponibilidadService;
import com.ChazApp.ChazApp.negocio.servicio.MenuService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ChazaApiController.class, ManejadorErroresApi.class})
@DisplayName("Pruebas Web MVC - ChazaApiController")
class ChazaApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuService menuService;

    @MockitoBean
    private ColaService colaService;

    @MockitoBean
    private DisponibilidadService disponibilidadService;

    @Test
    @DisplayName("GET /api/chazas retorna lista de chazas en JSON")
    void listarChazas_Ok() throws Exception {
        when(menuService.listarChazas()).thenReturn(List.of(
                new ChazaResumen(1L, "Burritos UNAL", "Desc", "Enfermería", "/img/burritos_banner.jpg", 6)
        ));

        mockMvc.perform(get("/api/chazas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Burritos UNAL"))
                .andExpect(jsonPath("$[0].productosDisponibles").value(6));
    }

    @Test
    @DisplayName("GET /api/chazas/{id}/menu retorna menú completo y 404 si no existe")
    void obtenerMenu_OkYNotFound() throws Exception {
        MenuChaza menu = new MenuChaza(1L, "Burritos UNAL", "Desc", "Enfermería", "/img/burritos_banner.jpg",
                List.of(new CategoriaMenu("Burritos",
                        List.of(new ProductoMenu(1L, "Burrito Lomo", "Rico", 11000, true)))));
        when(menuService.obtenerMenu(1L)).thenReturn(menu);
        when(menuService.obtenerMenu(99L)).thenThrow(new RecursoNoEncontradoException("La chaza 99 no existe."));

        mockMvc.perform(get("/api/chazas/1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chazaId").value(1))
                .andExpect(jsonPath("$.categorias[0].productos[0].nombre").value("Burrito Lomo"));

        mockMvc.perform(get("/api/chazas/99/menu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("La chaza 99 no existe."));
    }

    @Test
    @DisplayName("GET /api/chazas/{id}/disponibilidad retorna estado de productos")
    void consultarDisponibilidad_Ok() throws Exception {
        when(menuService.consultarDisponibilidad(1L))
                .thenReturn(List.of(new DisponibilidadProducto(1L, true), new DisponibilidadProducto(2L, false)));

        mockMvc.perform(get("/api/chazas/1/disponibilidad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].disponible").value(true))
                .andExpect(jsonPath("$[1].disponible").value(false));
    }

    @Test
    @DisplayName("PUT /api/chazas/{id}/productos/{productoId}/disponibilidad actualiza o retorna 400/404")
    void cambiarDisponibilidad_OkYErrores() throws Exception {
        when(disponibilidadService.cambiar(1L, 10L, false))
                .thenReturn(new DisponibilidadProducto(10L, false));
        when(disponibilidadService.cambiar(2L, 10L, false))
                .thenThrow(new PedidoInvalidoException("No puedes cambiar productos de otra chaza."));

        mockMvc.perform(put("/api/chazas/1/productos/10/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productoId").value(10))
                .andExpect(jsonPath("$.disponible").value(false));

        mockMvc.perform(put("/api/chazas/2/productos/10/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No puedes cambiar productos de otra chaza."));

        mockMvc.perform(put("/api/chazas/1/productos/10/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Indica si el producto queda disponible o no."));
    }

    @Test
    @DisplayName("Endpoints de cola CU-02 (cola, avanzar, listo) retornan estados esperados")
    void colaPedidos_Endpoints() throws Exception {
        PedidoCola pedidoPendiente = new PedidoCola(5L, "Camila", LocalDateTime.now(),
                "En preparación", "EN_PREPARACION", "Listo para recoger", "LISTO",
                true, true, List.of(new PedidoCola.ItemCola("Burrito Lomo", 1)), 11000);
        PedidoCola pedidoListo = new PedidoCola(5L, "Camila", LocalDateTime.now(),
                "Listo para recoger", "LISTO", null, null,
                false, false, List.of(new PedidoCola.ItemCola("Burrito Lomo", 1)), 11000);

        when(colaService.consultarCola(1L))
                .thenReturn(new ColaChaza(1L, "Burritos UNAL", List.of(pedidoPendiente), List.of()));
        when(colaService.avanzarEstado(1L, 5L)).thenReturn(pedidoPendiente);
        when(colaService.marcarListo(1L, 5L)).thenReturn(pedidoListo);
        when(colaService.marcarListo(1L, 6L))
                .thenThrow(new PedidoInvalidoException("Solo se puede marcar como listo un pedido en preparación."));

        mockMvc.perform(get("/api/chazas/1/cola"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendientes[0].id").value(5));

        mockMvc.perform(post("/api/chazas/1/pedidos/5/avanzar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoCodigo").value("EN_PREPARACION"));

        mockMvc.perform(post("/api/chazas/1/pedidos/5/listo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoCodigo").value("LISTO"));

        mockMvc.perform(post("/api/chazas/1/pedidos/6/listo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Solo se puede marcar como listo un pedido en preparación."));
    }
}
