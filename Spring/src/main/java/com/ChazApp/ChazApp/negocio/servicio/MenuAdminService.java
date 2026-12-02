package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.CategoriaRequest;
import com.ChazApp.ChazApp.negocio.dto.MenuAdmin;
import com.ChazApp.ChazApp.negocio.dto.MenuAdmin.CategoriaAdmin;
import com.ChazApp.ChazApp.negocio.dto.MenuAdmin.ProductoAdmin;
import com.ChazApp.ChazApp.negocio.dto.ProductoMenuRequest;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.Categoria;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.CategoriaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** CU-07: crear, modificar y retirar categorías y productos del menú. */
@Service
public class MenuAdminService {

    private final ChazaRepository chazaRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public MenuAdminService(ChazaRepository chazaRepository,
                            CategoriaRepository categoriaRepository,
                            ProductoRepository productoRepository) {
        this.chazaRepository = chazaRepository;
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public MenuAdmin obtener(Long chazaId) {
        Chaza chaza = buscarChaza(chazaId);
        List<Producto> productos = productoRepository.findByChaza_IdAndEliminadoFalseOrderByIdAsc(chazaId);
        Map<Long, List<ProductoAdmin>> porCategoria = new HashMap<>();
        for (Producto producto : productos) {
            if (producto.getCategoria() == null) continue;
            porCategoria.computeIfAbsent(producto.getCategoria().getId(), id -> new java.util.ArrayList<>())
                    .add(aProductoAdmin(producto));
        }
        List<CategoriaAdmin> categorias = categoriaRepository.findByChaza_IdAndEliminadaFalseOrderByOrdenAsc(chazaId).stream()
                .map(c -> new CategoriaAdmin(c.getId(), c.getNombre(), c.getOrden(),
                        List.copyOf(porCategoria.getOrDefault(c.getId(), List.of()))))
                .toList();
        return new MenuAdmin(chaza.getId(), chaza.getNombre(), categorias);
    }

    @Transactional
    public CategoriaAdmin crearCategoria(Long chazaId, CategoriaRequest request) {
        Chaza chaza = buscarChaza(chazaId);
        List<Categoria> existentes = categoriaRepository.findByChaza_IdAndEliminadaFalseOrderByOrdenAsc(chazaId);
        validarNombreCategoriaUnico(existentes, request.nombre(), null);
        int orden = existentes.stream().mapToInt(Categoria::getOrden).max().orElse(0) + 1;
        Categoria categoria = categoriaRepository.save(new Categoria(chaza, request.nombre().trim(), orden));
        return new CategoriaAdmin(categoria.getId(), categoria.getNombre(), categoria.getOrden(), List.of());
    }

    @Transactional
    public CategoriaAdmin renombrarCategoria(Long chazaId, Long categoriaId, CategoriaRequest request) {
        Categoria categoria = buscarCategoriaPropia(chazaId, categoriaId);
        validarNombreCategoriaUnico(categoriaRepository.findByChaza_IdAndEliminadaFalseOrderByOrdenAsc(chazaId),
                request.nombre(), categoriaId);
        categoria.renombrar(request.nombre().trim());
        categoriaRepository.save(categoria);
        List<ProductoAdmin> productos = productoRepository.findByChaza_IdAndEliminadoFalseOrderByIdAsc(chazaId)
                .stream().filter(p -> p.getCategoria() != null && p.getCategoria().getId().equals(categoriaId))
                .map(this::aProductoAdmin).toList();
        return new CategoriaAdmin(categoria.getId(), categoria.getNombre(), categoria.getOrden(), productos);
    }

    @Transactional
    public void eliminarCategoria(Long chazaId, Long categoriaId) {
        Categoria categoria = buscarCategoriaPropia(chazaId, categoriaId);
        if (productoRepository.existsByCategoria_IdAndEliminadoFalse(categoriaId)) {
            throw new PedidoInvalidoException("La categoría debe estar vacía antes de eliminarla.");
        }
        categoria.eliminar();
        categoriaRepository.save(categoria);
    }

    @Transactional
    public ProductoAdmin crearProducto(Long chazaId, ProductoMenuRequest request) {
        Chaza chaza = buscarChaza(chazaId);
        Categoria categoria = buscarCategoriaPropia(chazaId, request.categoriaId());
        Producto producto = new Producto(chaza, categoria, request.nombre().trim(),
                limpiar(request.descripcion()), request.precio());
        return aProductoAdmin(productoRepository.save(producto));
    }

    @Transactional
    public ProductoAdmin actualizarProducto(Long chazaId, Long productoId, ProductoMenuRequest request) {
        Producto producto = buscarProductoPropio(chazaId, productoId);
        Categoria categoria = buscarCategoriaPropia(chazaId, request.categoriaId());
        producto.actualizar(request.nombre().trim(), limpiar(request.descripcion()), request.precio(), categoria);
        return aProductoAdmin(productoRepository.save(producto));
    }

    @Transactional
    public String eliminarProducto(Long chazaId, Long productoId) {
        Producto producto = buscarProductoPropio(chazaId, productoId);
        String imagen = producto.getImagenUrl();
        producto.eliminar();
        productoRepository.save(producto);
        return imagen;
    }

    /** Guarda la nueva URL y devuelve la anterior para eliminar el archivo huérfano. */
    @Transactional
    public String cambiarImagen(Long chazaId, Long productoId, String nuevaUrl) {
        Producto producto = buscarProductoPropio(chazaId, productoId);
        String anterior = producto.getImagenUrl();
        producto.cambiarImagen(nuevaUrl);
        productoRepository.save(producto);
        return anterior;
    }

    private Chaza buscarChaza(Long chazaId) {
        return chazaRepository.findById(chazaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La chaza no existe."));
    }

    private Categoria buscarCategoriaPropia(Long chazaId, Long categoriaId) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La categoría no existe."));
        if (!categoria.getChaza().getId().equals(chazaId) || categoria.isEliminada())
            throw new RecursoNoEncontradoException("La categoría no pertenece a esta chaza.");
        return categoria;
    }

    private Producto buscarProductoPropio(Long chazaId, Long productoId) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El producto no existe."));
        if (!producto.getChaza().getId().equals(chazaId) || producto.isEliminado())
            throw new RecursoNoEncontradoException("El producto no pertenece a esta chaza.");
        return producto;
    }

    private void validarNombreCategoriaUnico(List<Categoria> categorias, String nombre, Long ignorarId) {
        boolean repetida = categorias.stream().anyMatch(c -> !c.getId().equals(ignorarId)
                && c.getNombre().equalsIgnoreCase(nombre.trim()));
        if (repetida) throw new PedidoInvalidoException("Ya existe una categoría con ese nombre.");
    }

    private ProductoAdmin aProductoAdmin(Producto p) {
        return new ProductoAdmin(p.getId(), p.getNombre(), p.getDescripcion(), p.getPrecio(),
                p.isDisponible(), p.getImagenUrl(), p.getCategoria() == null ? null : p.getCategoria().getId());
    }

    private String limpiar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
