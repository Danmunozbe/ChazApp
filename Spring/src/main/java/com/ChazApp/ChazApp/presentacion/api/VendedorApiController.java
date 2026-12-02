package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.CategoriaRequest;
import com.ChazApp.ChazApp.negocio.dto.ColaChaza;
import com.ChazApp.ChazApp.negocio.dto.DisponibilidadProducto;
import com.ChazApp.ChazApp.negocio.dto.MenuAdmin;
import com.ChazApp.ChazApp.negocio.dto.PedidoCola;
import com.ChazApp.ChazApp.negocio.dto.PedidoEntregaValidado;
import com.ChazApp.ChazApp.negocio.dto.ProductoMenuRequest;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.servicio.ColaService;
import com.ChazApp.ChazApp.negocio.servicio.DisponibilidadService;
import com.ChazApp.ChazApp.negocio.servicio.EntregaService;
import com.ChazApp.ChazApp.negocio.servicio.ImagenService;
import com.ChazApp.ChazApp.negocio.servicio.MenuAdminService;
import com.ChazApp.ChazApp.presentacion.seguridad.VendedorPrincipal;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Operaciones protegidas; la chaza se obtiene de la sesión, nunca de la URL. */
@RestController
@RequestMapping("/api/vendedor")
public class VendedorApiController {

    private static final String PEDIDO_VALIDADO = "pedidoPinValidado";
    private static final String VALIDADO_EN = "pedidoPinValidadoEn";
    private static final Duration VIGENCIA_VALIDACION = Duration.ofMinutes(2);

    private final MenuAdminService menuAdminService;
    private final DisponibilidadService disponibilidadService;
    private final ColaService colaService;
    private final EntregaService entregaService;
    private final ImagenService imagenService;
    private final Clock clock;

    public VendedorApiController(MenuAdminService menuAdminService,
                                 DisponibilidadService disponibilidadService,
                                 ColaService colaService,
                                 EntregaService entregaService,
                                 ImagenService imagenService,
                                 Clock clock) {
        this.menuAdminService = menuAdminService;
        this.disponibilidadService = disponibilidadService;
        this.colaService = colaService;
        this.entregaService = entregaService;
        this.imagenService = imagenService;
        this.clock = clock;
    }

    @GetMapping("/menu")
    public MenuAdmin menu(Authentication auth) {
        return menuAdminService.obtener(principal(auth).chazaId());
    }

    @PostMapping("/categorias")
    public MenuAdmin.CategoriaAdmin crearCategoria(Authentication auth,
                                                    @Valid @RequestBody CategoriaRequest request) {
        return menuAdminService.crearCategoria(principal(auth).chazaId(), request);
    }

    @PutMapping("/categorias/{categoriaId}")
    public MenuAdmin.CategoriaAdmin renombrarCategoria(Authentication auth,
                                                        @PathVariable Long categoriaId,
                                                        @Valid @RequestBody CategoriaRequest request) {
        return menuAdminService.renombrarCategoria(principal(auth).chazaId(), categoriaId, request);
    }

    @DeleteMapping("/categorias/{categoriaId}")
    public ResponseEntity<Void> eliminarCategoria(Authentication auth, @PathVariable Long categoriaId) {
        menuAdminService.eliminarCategoria(principal(auth).chazaId(), categoriaId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/productos")
    public MenuAdmin.ProductoAdmin crearProducto(Authentication auth,
                                                  @Valid @RequestBody ProductoMenuRequest request) {
        return menuAdminService.crearProducto(principal(auth).chazaId(), request);
    }

    @PutMapping("/productos/{productoId}")
    public MenuAdmin.ProductoAdmin actualizarProducto(Authentication auth,
                                                       @PathVariable Long productoId,
                                                       @Valid @RequestBody ProductoMenuRequest request) {
        return menuAdminService.actualizarProducto(principal(auth).chazaId(), productoId, request);
    }

    @DeleteMapping("/productos/{productoId}")
    public ResponseEntity<Void> eliminarProducto(Authentication auth, @PathVariable Long productoId) {
        String imagen = menuAdminService.eliminarProducto(principal(auth).chazaId(), productoId);
        imagenService.eliminarSiEsSubida(imagen);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/productos/{productoId}/disponibilidad")
    public DisponibilidadProducto disponibilidad(Authentication auth,
                                                  @PathVariable Long productoId,
                                                  @Valid @RequestBody CambioDisponibilidadRequest request) {
        return disponibilidadService.cambiar(principal(auth).chazaId(), productoId, request.disponible());
    }

    @PostMapping("/productos/{productoId}/imagen")
    public Map<String, String> subirImagen(Authentication auth,
                                           @PathVariable Long productoId,
                                           @RequestParam("archivo") MultipartFile archivo) {
        String nueva = imagenService.guardar(archivo);
        try {
            String anterior = menuAdminService.cambiarImagen(principal(auth).chazaId(), productoId, nueva);
            imagenService.eliminarSiEsSubida(anterior);
            return Map.of("imagenUrl", nueva);
        } catch (RuntimeException ex) {
            imagenService.eliminarSiEsSubida(nueva);
            throw ex;
        }
    }

    @GetMapping("/cola")
    public ColaChaza cola(Authentication auth) {
        return colaService.consultarCola(principal(auth).chazaId());
    }

    @PostMapping("/pedidos/{pedidoId}/avanzar")
    public PedidoCola avanzar(Authentication auth, @PathVariable Long pedidoId) {
        return colaService.avanzarEstado(principal(auth).chazaId(), pedidoId);
    }

    @PostMapping("/pedidos/{pedidoId}/listo")
    public PedidoCola listo(Authentication auth, @PathVariable Long pedidoId) {
        return colaService.marcarListo(principal(auth).chazaId(), pedidoId);
    }

    @PostMapping("/entregas/validar")
    public PedidoEntregaValidado validarPin(Authentication auth,
                                             @Valid @RequestBody PinRequest request,
                                             HttpSession session) {
        PedidoEntregaValidado pedido = entregaService.validarPin(principal(auth).chazaId(), request.pin());
        session.setAttribute(PEDIDO_VALIDADO, pedido.pedidoId());
        session.setAttribute(VALIDADO_EN, Instant.now(clock).toEpochMilli());
        return pedido;
    }

    @PostMapping("/pedidos/{pedidoId}/entregar")
    public ResponseEntity<Void> entregar(Authentication auth,
                                          @PathVariable Long pedidoId,
                                          @Valid @RequestBody PinRequest request,
                                          HttpSession session) {
        Object idValidado = session.getAttribute(PEDIDO_VALIDADO);
        Object validadoEn = session.getAttribute(VALIDADO_EN);
        if (!(idValidado instanceof Long id) || !(validadoEn instanceof Long instante)
                || !id.equals(pedidoId)
                || Duration.between(Instant.ofEpochMilli(instante), Instant.now(clock)).compareTo(VIGENCIA_VALIDACION) > 0) {
            throw new PedidoInvalidoException("Primero valida el PIN del pedido.");
        }
        entregaService.entregar(principal(auth).chazaId(), pedidoId, request.pin());
        session.removeAttribute(PEDIDO_VALIDADO);
        session.removeAttribute(VALIDADO_EN);
        return ResponseEntity.noContent().build();
    }

    private VendedorPrincipal principal(Authentication auth) {
        return (VendedorPrincipal) auth.getPrincipal();
    }
}
