package com.ChazApp.ChazApp.negocio.dto;

import java.util.List;

/** Menú editable de la chaza autenticada. */
public record MenuAdmin(Long chazaId, String chazaNombre, List<CategoriaAdmin> categorias) {
    public record CategoriaAdmin(Long id, String nombre, int orden, List<ProductoAdmin> productos) { }
    public record ProductoAdmin(Long id, String nombre, String descripcion, int precio,
                                boolean disponible, String imagenUrl, Long categoriaId) { }
}
