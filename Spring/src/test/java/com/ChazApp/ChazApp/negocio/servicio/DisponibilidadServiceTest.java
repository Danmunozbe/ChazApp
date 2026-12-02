package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.TestDataFactory;
import com.ChazApp.ChazApp.negocio.dto.DisponibilidadProducto;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - DisponibilidadService (CU-04)")
class DisponibilidadServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private DisponibilidadService disponibilidadService;

    private Chaza chaza1;
    private Producto producto;

    @BeforeEach
    void setUp() {
        chaza1 = TestDataFactory.chaza(1L, "Burritos UNAL", true);
        producto = TestDataFactory.producto(10L, chaza1, null, "Burrito Mixto", 11000, true);
    }

    @Test
    @DisplayName("cambiar() marca un producto como agotado y persiste el cambio")
    void cambiar_AAgotado_Exito() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));
        when(productoRepository.save(producto)).thenReturn(producto);

        DisponibilidadProducto resultado = disponibilidadService.cambiar(1L, 10L, false);

        assertEquals(10L, resultado.productoId());
        assertFalse(resultado.disponible());
        assertFalse(producto.isDisponible());
        verify(productoRepository).save(producto);
    }

    @Test
    @DisplayName("cambiar() reactiva un producto agotado a disponible")
    void cambiar_ADisponible_Exito() {
        producto.cambiarDisponibilidad(false);
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));
        when(productoRepository.save(producto)).thenReturn(producto);

        DisponibilidadProducto resultado = disponibilidadService.cambiar(1L, 10L, true);

        assertTrue(resultado.disponible());
        assertTrue(producto.isDisponible());
        verify(productoRepository).save(producto);
    }

    @Test
    @DisplayName("cambiar() lanza RecursoNoEncontradoException cuando el producto no existe")
    void cambiar_ProductoNoExiste() {
        when(productoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> disponibilidadService.cambiar(1L, 999L, false));
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("cambiar() lanza PedidoInvalidoException si el producto pertenece a otra chaza (CU-04-M01)")
    void cambiar_ProductoDeOtraChaza_Rechazado() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));

        PedidoInvalidoException ex = assertThrows(PedidoInvalidoException.class,
                () -> disponibilidadService.cambiar(2L, 10L, false));

        assertTrue(ex.getMessage().contains("otra chaza"));
        assertTrue(producto.isDisponible());
        verify(productoRepository, never()).save(any());
    }
}
