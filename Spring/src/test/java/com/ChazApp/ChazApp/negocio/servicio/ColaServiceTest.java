package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.TestDataFactory;
import com.ChazApp.ChazApp.negocio.dto.ColaChaza;
import com.ChazApp.ChazApp.negocio.dto.PedidoCola;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - ColaService (CU-02)")
class ColaServiceTest {

    @Mock
    private ChazaRepository chazaRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private ColaService colaService;

    private Chaza chaza1;
    private Chaza chaza2;
    private Producto producto;

    @BeforeEach
    void setUp() {
        chaza1 = TestDataFactory.chaza(1L, "Burritos UNAL", true);
        chaza2 = TestDataFactory.chaza(2L, "BOWLS UNAL", true);
        producto = TestDataFactory.producto(1L, chaza1, null, "Burrito Lomo", 11000, true);
    }

    @Test
    @DisplayName("consultarCola() separa pedidos pendientes y listos con banderas de transición correctas")
    void consultarCola_Exito() {
        Pedido pRecibido = TestDataFactory.pedido(10L, chaza1, "Ana", EstadoPedido.RECIBIDO,
                LocalDateTime.now().minusMinutes(5));
        pRecibido.agregarItem(producto, 1);

        Pedido pPrep = TestDataFactory.pedido(11L, chaza1, "Luis", EstadoPedido.EN_PREPARACION,
                LocalDateTime.now().minusMinutes(2));
        pPrep.agregarItem(producto, 2);

        Pedido pListo = TestDataFactory.pedido(12L, chaza1, "Sofia", EstadoPedido.LISTO,
                LocalDateTime.now().minusMinutes(10));
        pListo.agregarItem(producto, 1);

        when(chazaRepository.findById(1L)).thenReturn(Optional.of(chaza1));
        when(pedidoRepository.findByChaza_IdAndEstadoInOrderByFechaHoraAsc(eq(1L), anyList()))
                .thenReturn(List.of(pRecibido, pPrep));
        when(pedidoRepository.findByChaza_IdAndEstadoOrderByFechaHoraDesc(1L, EstadoPedido.LISTO))
                .thenReturn(List.of(pListo));

        ColaChaza cola = colaService.consultarCola(1L);

        assertEquals(1L, cola.chazaId());
        assertEquals(2, cola.pendientes().size());
        assertEquals(1, cola.listos().size());

        PedidoCola primero = cola.pendientes().get(0);
        assertTrue(primero.puedeAvanzar());
        assertFalse(primero.puedeMarcarListo());
        assertEquals("EN_PREPARACION", primero.siguienteEstadoCodigo());

        PedidoCola segundo = cola.pendientes().get(1);
        assertTrue(segundo.puedeAvanzar());
        assertTrue(segundo.puedeMarcarListo());
        assertEquals(22000, segundo.total());

        PedidoCola listo = cola.listos().get(0);
        assertFalse(listo.puedeAvanzar());
        assertFalse(listo.puedeMarcarListo());
        assertNull(listo.siguienteEstado());
    }

    @Test
    @DisplayName("consultarCola() lanza RecursoNoEncontradoException si la chaza no existe")
    void consultarCola_ChazaNoExiste() {
        when(chazaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> colaService.consultarCola(99L));
    }

    @Test
    @DisplayName("avanzarEstado() avanza de RECIBIDO a EN_PREPARACION y luego a LISTO")
    void avanzarEstado_Exito() {
        Pedido pedido = TestDataFactory.pedido(10L, chaza1, "Ana", EstadoPedido.RECIBIDO, LocalDateTime.now());
        pedido.agregarItem(producto, 1);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        PedidoCola enPrep = colaService.avanzarEstado(1L, 10L);
        assertEquals("EN_PREPARACION", enPrep.estadoCodigo());
        assertTrue(enPrep.puedeMarcarListo());

        PedidoCola listo = colaService.avanzarEstado(1L, 10L);
        assertEquals("LISTO", listo.estadoCodigo());
        assertFalse(listo.puedeAvanzar());
    }

    @Test
    @DisplayName("avanzarEstado() lanza PedidoInvalidoException si el pedido ya está LISTO")
    void avanzarEstado_YaListo() {
        Pedido pedido = TestDataFactory.pedido(10L, chaza1, "Ana", EstadoPedido.LISTO, LocalDateTime.now());
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        assertThrows(PedidoInvalidoException.class, () -> colaService.avanzarEstado(1L, 10L));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("avanzarEstado() lanza RecursoNoEncontradoException si el pedido no existe o es de otra chaza")
    void avanzarEstado_NoExisteOOtraChaza() {
        when(pedidoRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> colaService.avanzarEstado(1L, 99L));

        Pedido pedidoOtraChaza = TestDataFactory.pedido(20L, chaza2, "Ana", EstadoPedido.RECIBIDO, LocalDateTime.now());
        when(pedidoRepository.findById(20L)).thenReturn(Optional.of(pedidoOtraChaza));
        assertThrows(RecursoNoEncontradoException.class, () -> colaService.avanzarEstado(1L, 20L));
    }

    @Test
    @DisplayName("marcarListo() pasa a LISTO cuando el pedido está EN_PREPARACION")
    void marcarListo_DesdeEnPreparacion_Exito() {
        Pedido pedido = TestDataFactory.pedido(10L, chaza1, "Ana", EstadoPedido.EN_PREPARACION, LocalDateTime.now());
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        PedidoCola resultado = colaService.marcarListo(1L, 10L);

        assertEquals("LISTO", resultado.estadoCodigo());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    @DisplayName("marcarListo() rechaza pedidos en RECIBIDO o LISTO para evitar saltos inválidos")
    void marcarListo_EstadoInvalido_LanzaPedidoInvalido() {
        Pedido recibido = TestDataFactory.pedido(10L, chaza1, "Ana", EstadoPedido.RECIBIDO, LocalDateTime.now());
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(recibido));

        assertThrows(PedidoInvalidoException.class, () -> colaService.marcarListo(1L, 10L));

        Pedido listo = TestDataFactory.pedido(11L, chaza1, "Luis", EstadoPedido.LISTO, LocalDateTime.now());
        when(pedidoRepository.findById(11L)).thenReturn(Optional.of(listo));

        assertThrows(PedidoInvalidoException.class, () -> colaService.marcarListo(1L, 11L));
        verify(pedidoRepository, never()).save(any());
    }
}
