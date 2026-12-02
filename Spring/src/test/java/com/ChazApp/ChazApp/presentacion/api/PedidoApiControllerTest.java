package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.PedidoConfirmado;
import com.ChazApp.ChazApp.negocio.dto.ResultadoCompra;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException.ProductoAgotado;
import com.ChazApp.ChazApp.negocio.servicio.PedidoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {PedidoApiController.class, ManejadorErroresApi.class})
@DisplayName("Pruebas Web MVC - PedidoApiController")
class PedidoApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PedidoService pedidoService;

    @Test
    @DisplayName("POST /api/compras retorna 201 Created cuando el pedido es válido")
    void confirmarCompra_Valida_Retorna201() throws Exception {
        PedidoConfirmado confirmado = new PedidoConfirmado(1L, 1L, "Burritos UNAL", "Daniel",
                LocalDateTime.now(), "Recibido",
                List.of(new PedidoConfirmado.ItemConfirmado("Burrito Lomo", 2, 11000, 22000)), 22000);
        when(pedidoService.confirmarCarrito(any())).thenReturn(new ResultadoCompra(List.of(confirmado), 22000));

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreEstudiante": "Daniel",
                                  "items": [{"productoId": 1, "cantidad": 2}]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalGeneral").value(22000))
                .andExpect(jsonPath("$.pedidos[0].estado").value("Recibido"));
    }

    @Test
    @DisplayName("POST /api/compras retorna 409 Conflict con lista de agotados")
    void confirmarCompra_Agotados_Retorna409() throws Exception {
        when(pedidoService.confirmarCarrito(any()))
                .thenThrow(new ProductosAgotadosException(List.of(new ProductoAgotado(4L, "Burrito Chorizo"))));

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreEstudiante": "Daniel",
                                  "items": [{"productoId": 4, "cantidad": 1}]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.productosAgotados[0].productoId").value(4))
                .andExpect(jsonPath("$.productosAgotados[0].nombre").value("Burrito Chorizo"));
    }

    @Test
    @DisplayName("POST /api/compras retorna 400 Bad Request ante JSON inválido o errores de validación")
    void confirmarCompra_Invalida_Retorna400() throws Exception {
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreEstudiante": "   ",
                                  "items": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-invalido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido."));
    }
}
