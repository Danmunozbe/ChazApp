package com.ChazApp.ChazApp.persistencia;

import com.ChazApp.ChazApp.TestDataFactory;
import com.ChazApp.ChazApp.persistencia.entidad.Categoria;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.CategoriaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@DisplayName("Pruebas de Integración JPA - Repositorios y Entidades")
class PersistenciaJpaIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ChazaRepository chazaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Test
    @DisplayName("Chaza, Categoria y Producto persisten y se consultan respetando orden y filtros")
    void consultasMenuYDisponibilidad() {
        Chaza abierta1 = entityManager.persist(TestDataFactory.chaza(null, "Chaza B", true));
        Chaza cerrada = entityManager.persist(TestDataFactory.chaza(null, "Chaza Cerrada", false));
        Chaza abierta2 = entityManager.persist(TestDataFactory.chaza(null, "Chaza A", true));

        Categoria cat2 = entityManager.persist(TestDataFactory.categoria(null, abierta1, "Bebidas", 2));
        Categoria cat1 = entityManager.persist(TestDataFactory.categoria(null, abierta1, "Platos", 1));

        entityManager.persist(TestDataFactory.producto(null, abierta1, cat1, "Producto 1", 10000, true));
        entityManager.persist(TestDataFactory.producto(null, abierta1, cat1, "Producto 2", 12000, false));
        entityManager.persist(TestDataFactory.producto(null, abierta1, cat2, "Jugo", 3500, true));
        entityManager.persist(TestDataFactory.producto(null, cerrada, null, "Oculto", 5000, true));
        entityManager.flush();
        entityManager.clear();

        List<Chaza> activas = chazaRepository.findByActivaTrueOrderByIdAsc();
        assertEquals(2, activas.size());
        assertEquals(abierta1.getId(), activas.get(0).getId());
        assertEquals(abierta2.getId(), activas.get(1).getId());

        List<Categoria> categorias = categoriaRepository.findByChaza_IdOrderByOrdenAsc(abierta1.getId());
        assertEquals(List.of("Platos", "Bebidas"), categorias.stream().map(Categoria::getNombre).toList());

        assertEquals(3, productoRepository.findByChaza_IdOrderByIdAsc(abierta1.getId()).size());
        assertEquals(2L, productoRepository.countByChaza_IdAndDisponibleTrue(abierta1.getId()));
    }

    @Test
    @DisplayName("PedidoRepository ordena pendientes FIFO por fechaHora ASC y listos por fechaHora DESC")
    void consultasColaPedidos() {
        Chaza chaza = entityManager.persist(TestDataFactory.chaza(null, "Burritos UNAL", true));
        Producto prod = entityManager.persist(TestDataFactory.producto(null, chaza, null, "Burrito", 11000, true));

        LocalDateTime base = LocalDateTime.of(2026, 12, 1, 12, 0);
        Pedido p2 = new Pedido(chaza, "Segundo", base.plusMinutes(5));
        p2.agregarItem(prod, 1);
        p2.cambiarEstado(EstadoPedido.EN_PREPARACION);

        Pedido p1 = new Pedido(chaza, "Primero", base);
        p1.agregarItem(prod, 2);

        Pedido pListoViejo = new Pedido(chaza, "ListoViejo", base.minusMinutes(10));
        pListoViejo.agregarItem(prod, 1);
        pListoViejo.cambiarEstado(EstadoPedido.EN_PREPARACION);
        pListoViejo.cambiarEstado(EstadoPedido.LISTO);

        Pedido pListoReciente = new Pedido(chaza, "ListoReciente", base.minusMinutes(2));
        pListoReciente.agregarItem(prod, 1);
        pListoReciente.cambiarEstado(EstadoPedido.EN_PREPARACION);
        pListoReciente.cambiarEstado(EstadoPedido.LISTO);

        entityManager.persist(p2);
        entityManager.persist(p1);
        entityManager.persist(pListoViejo);
        entityManager.persist(pListoReciente);
        entityManager.flush();
        entityManager.clear();

        List<Pedido> pendientes = pedidoRepository.findByChaza_IdAndEstadoInOrderByFechaHoraAsc(
                chaza.getId(), List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION));
        assertEquals(List.of("Primero", "Segundo"), pendientes.stream().map(Pedido::getNombreEstudiante).toList());
        assertEquals(22000, pendientes.get(0).getTotal());

        List<Pedido> listos = pedidoRepository.findByChaza_IdAndEstadoOrderByFechaHoraDesc(
                chaza.getId(), EstadoPedido.LISTO);
        assertEquals(List.of("ListoReciente", "ListoViejo"), listos.stream().map(Pedido::getNombreEstudiante).toList());
    }
}
