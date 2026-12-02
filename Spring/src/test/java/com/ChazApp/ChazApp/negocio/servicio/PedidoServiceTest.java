package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.TestDataFactory;
import com.ChazApp.ChazApp.negocio.dto.PedidoConfirmado;
import com.ChazApp.ChazApp.negocio.dto.ResultadoCompra;
import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido;
import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido.ItemSolicitud;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - PedidoService (CU-01)")
class PedidoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private PedidoService pedidoService;

    private Chaza chaza1;
    private Chaza chaza2;
    private Chaza chazaCerrada;
    private Producto burritoLomo;
    private Producto jugoBurritos;
    private Producto bowlPollo;
    private Producto productoAgotado;
    private Producto productoChazaCerrada;

    @BeforeEach
    void setUp() {
        chaza1 = TestDataFactory.chaza(1L, "Burritos UNAL", true);
        chaza2 = TestDataFactory.chaza(2L, "BOWLS UNAL", true);
        chazaCerrada = TestDataFactory.chaza(3L, "Chaza Cerrada", false);

        burritoLomo = TestDataFactory.producto(1L, chaza1, null, "Burrito Lomo", 11000, true);
        jugoBurritos = TestDataFactory.producto(2L, chaza1, null, "Jugo Natural", 4000, true);
        bowlPollo = TestDataFactory.producto(3L, chaza2, null, "Bowl Pollo", 12000, true);
        productoAgotado = TestDataFactory.producto(4L, chaza1, null, "Burrito Chorizo", 11000, false);
        productoChazaCerrada = TestDataFactory.producto(5L, chazaCerrada, null, "Salchipapa", 12000, true);
    }

    @Test
    @DisplayName("confirmarCarrito() crea un pedido por cada chaza, acumula ítems repetidos y calcula totales")
    void confirmarCarrito_MultiChaza_Exito() {
        SolicitudPedido solicitud = new SolicitudPedido("  Laura Gómez  ", List.of(
                new ItemSolicitud(1L, 1),
                new ItemSolicitud(3L, 2),
                new ItemSolicitud(1L, 2),
                new ItemSolicitud(2L, 1)
        ));

        when(productoRepository.findAllById(anyIterable()))
                .thenReturn(List.of(burritoLomo, jugoBurritos, bowlPollo));

        AtomicLong secuencia = new AtomicLong(100L);
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", secuencia.getAndIncrement());
            return p;
        });

        ResultadoCompra resultado = pedidoService.confirmarCarrito(solicitud);

        assertEquals(2, resultado.pedidos().size());
        PedidoConfirmado pChaza1 = resultado.pedidos().get(0);
        assertEquals(1L, pChaza1.chazaId());
        assertEquals("Laura Gómez", pChaza1.nombreEstudiante());
        assertEquals(EstadoPedido.RECIBIDO.getEtiqueta(), pChaza1.estado());
        assertEquals(3, pChaza1.items().get(0).cantidad());
        assertEquals(37000, pChaza1.total());

        PedidoConfirmado pChaza2 = resultado.pedidos().get(1);
        assertEquals(2L, pChaza2.chazaId());
        assertEquals(24000, pChaza2.total());

        assertEquals(61000, resultado.totalGeneral());
        verify(pedidoRepository, times(2)).save(any(Pedido.class));
    }

    @Test
    @DisplayName("confirmarCarrito() lanza ProductosAgotadosException si hay productos agotados (CU-01-M01)")
    void confirmarCarrito_ProductosAgotados_Lanza409() {
        Producto otroAgotado = TestDataFactory.producto(6L, chaza2, null, "Bowl Vegano", 11000, false);
        SolicitudPedido solicitud = new SolicitudPedido("Carlos", List.of(
                new ItemSolicitud(1L, 1),
                new ItemSolicitud(4L, 1),
                new ItemSolicitud(6L, 2)
        ));

        when(productoRepository.findAllById(anyIterable()))
                .thenReturn(List.of(burritoLomo, productoAgotado, otroAgotado));

        ProductosAgotadosException ex = assertThrows(ProductosAgotadosException.class,
                () -> pedidoService.confirmarCarrito(solicitud));

        assertEquals(2, ex.getProductosAgotados().size());
        assertTrue(ex.getMessage().contains("Burrito Chorizo"));
        assertTrue(ex.getMessage().contains("Bowl Vegano"));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("confirmarCarrito() lanza PedidoInvalidoException si el producto no existe")
    void confirmarCarrito_ProductoInexistente() {
        SolicitudPedido solicitud = new SolicitudPedido("Carlos", List.of(new ItemSolicitud(999L, 1)));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of());

        assertThrows(PedidoInvalidoException.class, () -> pedidoService.confirmarCarrito(solicitud));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("confirmarCarrito() lanza PedidoInvalidoException si la chaza está cerrada (activa=false)")
    void confirmarCarrito_ChazaCerrada() {
        SolicitudPedido solicitud = new SolicitudPedido("Carlos", List.of(new ItemSolicitud(5L, 1)));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(productoChazaCerrada));

        PedidoInvalidoException ex = assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(solicitud));

        assertTrue(ex.getMessage().contains("cerrada"));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("confirmarCarrito() lanza PedidoInvalidoException si la cantidad acumulada supera el límite de 20")
    void confirmarCarrito_CantidadAcumuladaExcedeLimite() {
        SolicitudPedido solicitud = new SolicitudPedido("Carlos", List.of(
                new ItemSolicitud(1L, 12),
                new ItemSolicitud(1L, 9)
        ));
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(burritoLomo));

        PedidoInvalidoException ex = assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(solicitud));

        assertTrue(ex.getMessage().contains("20"));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("confirmarCarrito() valida entradas nulas, en blanco, carrito vacío o cantidad <= 0")
    void confirmarCarrito_EntradasInvalidas() {
        assertThrows(PedidoInvalidoException.class, () -> pedidoService.confirmarCarrito(null));
        assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(new SolicitudPedido("   ", List.of(new ItemSolicitud(1L, 1)))));
        assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(new SolicitudPedido("Ana", List.of())));
        assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(new SolicitudPedido("Ana", List.of(new ItemSolicitud(1L, 0)))));
        assertThrows(PedidoInvalidoException.class,
                () -> pedidoService.confirmarCarrito(new SolicitudPedido("Ana", List.of(new ItemSolicitud(null, 1)))));
    }

    @Test
    @DisplayName("obtenerPedido() retorna el detalle cuando el pedido existe")
    void obtenerPedido_Exito() {
        Pedido pedido = TestDataFactory.pedido(50L, chaza1, "Andrés", EstadoPedido.RECIBIDO, LocalDateTime.now());
        pedido.agregarItem(burritoLomo, 2);
        when(pedidoRepository.findById(50L)).thenReturn(Optional.of(pedido));

        PedidoConfirmado dto = pedidoService.obtenerPedido(50L);

        assertEquals(50L, dto.id());
        assertEquals("Andrés", dto.nombreEstudiante());
        assertEquals(22000, dto.total());
    }

    @Test
    @DisplayName("obtenerPedido() lanza RecursoNoEncontradoException cuando no existe")
    void obtenerPedido_NoExiste() {
        when(pedidoRepository.findById(50L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> pedidoService.obtenerPedido(50L));
    }
}
