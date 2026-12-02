package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.negocio.dto.CategoriaRequest;
import com.ChazApp.ChazApp.negocio.dto.ProductoMenuRequest;
import com.ChazApp.ChazApp.negocio.dto.ResultadoCompra;
import com.ChazApp.ChazApp.negocio.dto.SeguimientoPedido;
import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.servicio.ColaService;
import com.ChazApp.ChazApp.negocio.servicio.DisponibilidadService;
import com.ChazApp.ChazApp.negocio.servicio.EntregaService;
import com.ChazApp.ChazApp.negocio.servicio.MenuAdminService;
import com.ChazApp.ChazApp.negocio.servicio.MenuService;
import com.ChazApp.ChazApp.negocio.servicio.PedidoService;
import com.ChazApp.ChazApp.negocio.servicio.SeguimientoPedidoService;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class IncrementoNegocioIntegrationTests {

    @Autowired PedidoService pedidoService;
    @Autowired ColaService colaService;
    @Autowired SeguimientoPedidoService seguimientoService;
    @Autowired EntregaService entregaService;
    @Autowired MenuAdminService menuAdminService;
    @Autowired MenuService menuService;
    @Autowired DisponibilidadService disponibilidadService;
    @Autowired ChazaRepository chazaRepository;
    @Autowired ProductoRepository productoRepository;

    @Test
    void pedidoGeneraPinAlQuedarListoYSeEntrega() {
        Chaza chaza = chazaRepository.findByNombreIgnoreCase("Burritos UNAL").orElseThrow();
        Producto producto = productoRepository.findByChaza_IdAndEliminadoFalseOrderByIdAsc(chaza.getId())
                .stream().filter(Producto::isDisponible).findFirst().orElseThrow();
        ResultadoCompra compra = pedidoService.confirmarCarrito(new SolicitudPedido("Ana",
                List.of(new SolicitudPedido.ItemSolicitud(producto.getId(), 1))));
        var confirmado = compra.pedidos().getFirst();

        colaService.avanzarEstado(chaza.getId(), confirmado.id());
        colaService.marcarListo(chaza.getId(), confirmado.id());
        SeguimientoPedido listo = seguimientoService.consultar(confirmado.tokenSeguimiento());

        assertEquals("LISTO", listo.estadoCodigo());
        assertTrue(listo.pin().matches("\\d{4}"));
        String pinIncorrecto = String.format("%04d", (Integer.parseInt(listo.pin()) + 1) % 10_000);
        assertThrows(PedidoInvalidoException.class,
                () -> entregaService.entregar(chaza.getId(), confirmado.id(), pinIncorrecto));

        entregaService.validarPin(chaza.getId(), listo.pin());
        entregaService.entregar(chaza.getId(), confirmado.id(), listo.pin());
        SeguimientoPedido entregado = seguimientoService.consultar(confirmado.tokenSeguimiento());
        assertEquals("ENTREGADO", entregado.estadoCodigo());
        assertNull(entregado.pin());
    }

    @Test
    void publicarEditarYRetirarProductoConservaElMenuConsistente() {
        Chaza chaza = chazaRepository.findByNombreIgnoreCase("Burritos UNAL").orElseThrow();
        var categoria = menuAdminService.crearCategoria(chaza.getId(), new CategoriaRequest("Temporal"));
        var producto = menuAdminService.crearProducto(chaza.getId(),
                new ProductoMenuRequest("Producto temporal", "Descripción", 5000, categoria.id()));
        assertTrue(menuService.obtenerMenu(chaza.getId()).categorias().stream()
                .flatMap(c -> c.productos().stream()).anyMatch(p -> p.id().equals(producto.id())));

        menuAdminService.actualizarProducto(chaza.getId(), producto.id(),
                new ProductoMenuRequest("Producto editado", "Nueva", 5500, categoria.id()));
        menuAdminService.eliminarProducto(chaza.getId(), producto.id());
        assertFalse(menuService.obtenerMenu(chaza.getId()).categorias().stream()
                .flatMap(c -> c.productos().stream()).anyMatch(p -> p.id().equals(producto.id())));
        menuAdminService.eliminarCategoria(chaza.getId(), categoria.id());
    }

    @Test
    void vendedorNoPuedeCambiarUnProductoDeOtraChaza() {
        Chaza burritos = chazaRepository.findByNombreIgnoreCase("Burritos UNAL").orElseThrow();
        Chaza bowls = chazaRepository.findByNombreIgnoreCase("BOWLS UNAL").orElseThrow();
        Producto productoBowls = productoRepository.findByChaza_IdAndEliminadoFalseOrderByIdAsc(bowls.getId()).getFirst();
        assertThrows(PedidoInvalidoException.class,
                () -> disponibilidadService.cambiar(burritos.getId(), productoBowls.getId(), false));
    }
}
