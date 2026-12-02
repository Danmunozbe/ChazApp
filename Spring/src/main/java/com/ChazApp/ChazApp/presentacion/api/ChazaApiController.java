package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.ChazaResumen;
import com.ChazApp.ChazApp.negocio.dto.DisponibilidadProducto;
import com.ChazApp.ChazApp.negocio.dto.MenuChaza;
import com.ChazApp.ChazApp.negocio.servicio.MenuService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API pública de consulta (CU-05). Las operaciones de vendedor están en /api/vendedor. */
@RestController
@RequestMapping("/api/chazas")
public class ChazaApiController {

    private final MenuService menuService;

    public ChazaApiController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public List<ChazaResumen> listar() { return menuService.listarChazas(); }

    @GetMapping("/{id}/menu")
    public MenuChaza menu(@PathVariable Long id) { return menuService.obtenerMenu(id); }

    @GetMapping("/{id}/disponibilidad")
    public List<DisponibilidadProducto> disponibilidad(@PathVariable Long id) {
        return menuService.consultarDisponibilidad(id);
    }
}
