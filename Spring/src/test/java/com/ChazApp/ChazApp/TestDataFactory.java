package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.persistencia.entidad.Categoria;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Constructor;
import java.time.LocalDateTime;

/**
 * Fábrica auxiliar para instanciar entidades JPA en pruebas sin alterar sus constructores de dominio.
 */
public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static Chaza chaza(Long id, String nombre, boolean activa) {
        Chaza chaza = instanciar(Chaza.class);
        ReflectionTestUtils.setField(chaza, "id", id);
        ReflectionTestUtils.setField(chaza, "nombre", nombre);
        ReflectionTestUtils.setField(chaza, "descripcion", "Descripción " + nombre);
        ReflectionTestUtils.setField(chaza, "ubicacion", "Campus UNAL");
        ReflectionTestUtils.setField(chaza, "imagenUrl", "/img/burritos_banner.jpg");
        ReflectionTestUtils.setField(chaza, "activa", activa);
        return chaza;
    }

    public static Categoria categoria(Long id, Chaza chaza, String nombre, int orden) {
        Categoria categoria = instanciar(Categoria.class);
        ReflectionTestUtils.setField(categoria, "id", id);
        ReflectionTestUtils.setField(categoria, "chaza", chaza);
        ReflectionTestUtils.setField(categoria, "nombre", nombre);
        ReflectionTestUtils.setField(categoria, "orden", orden);
        return categoria;
    }

    public static Producto producto(Long id, Chaza chaza, Categoria categoria, String nombre, int precio, boolean disponible) {
        Producto producto = instanciar(Producto.class);
        ReflectionTestUtils.setField(producto, "id", id);
        ReflectionTestUtils.setField(producto, "chaza", chaza);
        ReflectionTestUtils.setField(producto, "categoria", categoria);
        ReflectionTestUtils.setField(producto, "nombre", nombre);
        ReflectionTestUtils.setField(producto, "descripcion", "Detalle " + nombre);
        ReflectionTestUtils.setField(producto, "precio", precio);
        ReflectionTestUtils.setField(producto, "disponible", disponible);
        return producto;
    }

    public static Pedido pedido(Long id, Chaza chaza, String estudiante, EstadoPedido estado, LocalDateTime fechaHora) {
        Pedido pedido = new Pedido(chaza, estudiante, fechaHora);
        ReflectionTestUtils.setField(pedido, "id", id);
        ReflectionTestUtils.setField(pedido, "estado", estado);
        return pedido;
    }

    private static <T> T instanciar(Class<T> clase) {
        try {
            Constructor<T> ctor = clase.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo instanciar " + clase.getSimpleName(), e);
        }
    }
}
