package com.ChazApp.ChazApp.persistencia;

import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido;
import com.ChazApp.ChazApp.negocio.servicio.PedidoService;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:chazapp_pedido_it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
class PedidoPersistenciaIntegrationTest {

    @Autowired private PedidoService pedidoService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private PedidoRepository pedidoRepository;

    @Test
    @Transactional
    void compraSeGuardaYSeConsultaPorTokenEnH2() {
        var producto = productoRepository.findByChaza_IdAndEliminadoFalseOrderByIdAsc(1L).stream()
                .filter(p -> p.isDisponible())
                .findFirst()
                .orElseThrow(() -> new AssertionError("No hay productos de prueba disponibles para Burritos UNAL"));

        var resultado = pedidoService.confirmarCarrito(new SolicitudPedido("Integración", List.of(
                new SolicitudPedido.ItemSolicitud(producto.getId(), 1))));

        assertEquals(1, resultado.pedidos().size());
        var confirmado = resultado.pedidos().getFirst();
        var persistido = pedidoRepository.findByTokenSeguimiento(confirmado.tokenSeguimiento()).orElseThrow();
        assertEquals(confirmado.id(), persistido.getId());
        assertEquals("Integración", persistido.getNombreEstudiante());
        assertEquals(1, persistido.getItems().size());
        assertEquals(confirmado.total(), persistido.getTotal());
    }
}
