package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.TestDataFactory;
import com.ChazApp.ChazApp.negocio.dto.ChazaResumen;
import com.ChazApp.ChazApp.negocio.dto.DisponibilidadProducto;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.Categoria;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.CategoriaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - MenuService (CU-05)")
class MenuServiceTest {

    @Mock
    private ChazaRepository chazaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private MenuService menuService;

    private Chaza chaza1;
    private Chaza chaza2;
    private Categoria catBurritos;
    private Categoria catBebidas;
    private Categoria catVacia;

    @BeforeEach
    void setUp() {
        chaza1 = TestDataFactory.chaza(1L, "Burritos UNAL", true);
        chaza2 = TestDataFactory.chaza(2L, "BOWLS UNAL", true);
        catBurritos = TestDataFactory.categoria(10L, chaza1, "Burritos", 1);
        catBebidas = TestDataFactory.categoria(11L, chaza1, "Bebidas", 2);
        catVacia = TestDataFactory.categoria(12L, chaza1, "Postres", 3);
    }

    @Test
    @DisplayName("listarChazas() retorna las chazas activas con conteo de productos disponibles")
    void listarChazas_Exito() {
        when(chazaRepository.findByActivaTrueOrderByIdAsc()).thenReturn(List.of(chaza1, chaza2));
        when(productoRepository.countByChaza_IdAndDisponibleTrue(1L)).thenReturn(5L);
        when(productoRepository.countByChaza_IdAndDisponibleTrue(2L)).thenReturn(0L);

        List<ChazaResumen> resultado = menuService.listarChazas();

        assertEquals(2, resultado.size());
        assertEquals("Burritos UNAL", resultado.get(0).nombre());
        assertEquals(5L, resultado.get(0).productosDisponibles());
        assertEquals("BOWLS UNAL", resultado.get(1).nombre());
        assertEquals(0L, resultado.get(1).productosDisponibles());
        verify(chazaRepository).findByActivaTrueOrderByIdAsc();
    }

    @Test
    @DisplayName("obtenerMenu() agrupa por categorías ordenadas, omite categorías vacías y agrupa sin categoría en Otros")
    void obtenerMenu_AgrupaCategoriasYOtros() {
        Producto p1 = TestDataFactory.producto(1L, chaza1, catBurritos, "Burrito Lomo", 11000, true);
        Producto p2 = TestDataFactory.producto(2L, chaza1, catBurritos, "Burrito Chorizo", 11000, false);
        Producto p3 = TestDataFactory.producto(3L, chaza1, catBebidas, "Jugo Hit", 3500, true);
        Producto p4 = TestDataFactory.producto(4L, chaza1, null, "Servilleta Extra", 500, true);

        when(chazaRepository.findById(1L)).thenReturn(Optional.of(chaza1));
        when(productoRepository.findByChaza_IdOrderByIdAsc(1L)).thenReturn(List.of(p1, p2, p3, p4));
        when(categoriaRepository.findByChaza_IdOrderByOrdenAsc(1L))
                .thenReturn(List.of(catBurritos, catBebidas, catVacia));

        MenuChaza menu = menuService.obtenerMenu(1L);

        assertEquals(1L, menu.chazaId());
        assertEquals("Burritos UNAL", menu.nombre());
        assertEquals(3, menu.categorias().size());
        assertEquals("Burritos", menu.categorias().get(0).nombre());
        assertEquals(2, menu.categorias().get(0).productos().size());
        assertTrue(menu.categorias().get(0).productos().get(0).disponible());
        assertFalse(menu.categorias().get(0).productos().get(1).disponible());
        assertEquals("Bebidas", menu.categorias().get(1).nombre());
        assertEquals("Otros", menu.categorias().get(2).nombre());
        assertEquals("Servilleta Extra", menu.categorias().get(2).productos().get(0).nombre());
    }

    @Test
    @DisplayName("obtenerMenu() lanza RecursoNoEncontradoException cuando la chaza no existe")
    void obtenerMenu_ChazaNoExiste() {
        when(chazaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> menuService.obtenerMenu(99L));
        verify(productoRepository, never()).findByChaza_IdOrderByIdAsc(anyLong());
    }

    @Test
    @DisplayName("consultarDisponibilidad() retorna la disponibilidad actual de cada producto de la chaza")
    void consultarDisponibilidad_Exito() {
        Producto p1 = TestDataFactory.producto(1L, chaza1, catBurritos, "Burrito Lomo", 11000, true);
        Producto p2 = TestDataFactory.producto(2L, chaza1, catBurritos, "Burrito Chorizo", 11000, false);

        when(chazaRepository.findById(1L)).thenReturn(Optional.of(chaza1));
        when(productoRepository.findByChaza_IdOrderByIdAsc(1L)).thenReturn(List.of(p1, p2));

        List<DisponibilidadProducto> resultado = menuService.consultarDisponibilidad(1L);

        assertEquals(2, resultado.size());
        assertEquals(new DisponibilidadProducto(1L, true), resultado.get(0));
        assertEquals(new DisponibilidadProducto(2L, false), resultado.get(1));
    }

    @Test
    @DisplayName("consultarDisponibilidad() lanza RecursoNoEncontradoException cuando la chaza no existe")
    void consultarDisponibilidad_ChazaNoExiste() {
        when(chazaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> menuService.consultarDisponibilidad(99L));
    }
}
