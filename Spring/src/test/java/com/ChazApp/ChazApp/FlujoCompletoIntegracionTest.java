package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Pruebas de Integración End-to-End - Flujo completo ChazApp (CU-05, CU-04, CU-01, CU-02)")
class FlujoCompletoIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChazaRepository chazaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    @DisplayName("Flujo integrado completo: carga inicial, disponibilidad, pedido multi-chaza, cola y aislamiento")
    void flujoCompletoCompradorYVendedor() throws Exception {
        // 1. Verificar carga condicional de datos iniciales en BD aislada
        assertEquals(3, chazaRepository.count());

        List<Producto> prodsChaza1 = productoRepository.findByChaza_IdOrderByIdAsc(1L);
        List<Producto> prodsChaza2 = productoRepository.findByChaza_IdOrderByIdAsc(2L);
        assertFalse(prodsChaza1.isEmpty());
        assertFalse(prodsChaza2.isEmpty());

        Long prod1Chaza1 = prodsChaza1.get(0).getId();
        Long prod2Chaza1 = prodsChaza1.get(1).getId();
        Long prod1Chaza2 = prodsChaza2.get(0).getId();

        // 2. Comprador consulta página principal, listado de chazas y menú (CU-05)
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ChazApp")));

        mockMvc.perform(get("/api/chazas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nombre").value("Burritos UNAL"));

        mockMvc.perform(get("/api/chazas/1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorias", hasSize(2)));

        // 3. Vendedor de chaza 1 marca producto como agotado (CU-04) y se refleja en comprador
        mockMvc.perform(put("/api/chazas/1/productos/" + prod2Chaza1 + "/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false));

        mockMvc.perform(get("/api/chazas/1/disponibilidad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.productoId==" + prod2Chaza1 + ")].disponible", contains(false)));

        // 4. Aislamiento entre chazas: vendedor de chaza 2 no puede modificar producto de chaza 1 (CU-04-M01)
        mockMvc.perform(put("/api/chazas/2/productos/" + prod1Chaza1 + "/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":false}"))
                .andExpect(status().isBadRequest());

        // 5. Comprador intenta pedir producto agotado -> 409 Conflict (CU-01-M01)
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreEstudiante": "Mateo",
                                  "items": [
                                    {"productoId": %d, "cantidad": 1},
                                    {"productoId": %d, "cantidad": 1}
                                  ]
                                }
                                """.formatted(prod1Chaza1, prod2Chaza1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.productosAgotados[0].productoId").value(prod2Chaza1));

        // 6. Comprador confirma carrito multi-chaza con productos disponibles -> 201 Created (CU-01)
        MvcResult compraResult = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreEstudiante": "Mateo",
                                  "items": [
                                    {"productoId": %d, "cantidad": 2},
                                    {"productoId": %d, "cantidad": 1}
                                  ]
                                }
                                """.formatted(prod1Chaza1, prod1Chaza2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pedidos", hasSize(2)))
                .andExpect(jsonPath("$.pedidos[0].estado").value("Recibido"))
                .andExpect(jsonPath("$.pedidos[1].estado").value("Recibido"))
                .andReturn();

        String jsonCompra = compraResult.getResponse().getContentAsString();
        Matcher idMatcher = Pattern.compile("\"id\":(\\d+),\"chazaId\":1").matcher(jsonCompra);
        assertTrue(idMatcher.find(), "Debe encontrarse el id del pedido creado para chaza 1");
        long pedidoChaza1Id = Long.parseLong(idMatcher.group(1));

        // 7. Vendedor de chaza 1 gestiona su cola (CU-02)
        mockMvc.perform(get("/api/chazas/1/cola"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendientes[?(@.id==" + pedidoChaza1Id + ")].estadoCodigo", contains("RECIBIDO")));

        // No puede saltar de RECIBIDO a LISTO directamente
        mockMvc.perform(post("/api/chazas/1/pedidos/" + pedidoChaza1Id + "/listo"))
                .andExpect(status().isBadRequest());

        // Vendedor de chaza 2 no puede gestionar pedidos de chaza 1
        mockMvc.perform(post("/api/chazas/2/pedidos/" + pedidoChaza1Id + "/avanzar"))
                .andExpect(status().isNotFound());

        // Avanza RECIBIDO -> EN_PREPARACION
        mockMvc.perform(post("/api/chazas/1/pedidos/" + pedidoChaza1Id + "/avanzar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoCodigo").value("EN_PREPARACION"));

        // Marca LISTO (EN_PREPARACION -> LISTO) y aparece en cola de listos
        mockMvc.perform(post("/api/chazas/1/pedidos/" + pedidoChaza1Id + "/listo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoCodigo").value("LISTO"));

        mockMvc.perform(get("/api/chazas/1/cola"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listos[?(@.id==" + pedidoChaza1Id + ")].estadoCodigo", contains("LISTO")));

        // 8. Restaurar disponibilidad del producto en BD de pruebas
        mockMvc.perform(put("/api/chazas/1/productos/" + prod2Chaza1 + "/disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":true}"))
                .andExpect(status().isOk());
    }
}
