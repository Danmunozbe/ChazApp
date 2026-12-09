package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.CompradorAutenticado;
import com.ChazApp.ChazApp.negocio.servicio.AutenticacionCompradorService;
import com.ChazApp.ChazApp.negocio.servicio.VerificacionCorreoService;
import com.ChazApp.ChazApp.presentacion.seguridad.CompradorPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Registro, verificación de correo por PIN e inicio de sesión del comprador. */
@RestController
@RequestMapping("/api/comprador")
public class AutenticacionCompradorApiController {

    private final AutenticacionCompradorService autenticacionService;
    private final VerificacionCorreoService verificacionService;
    private final SecurityContextRepository securityContextRepository;

    public AutenticacionCompradorApiController(
            AutenticacionCompradorService autenticacionService,
            VerificacionCorreoService verificacionService,
            SecurityContextRepository securityContextRepository) {
        this.autenticacionService = autenticacionService;
        this.verificacionService = verificacionService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/sesion")
    public SesionCompradorResponse sesion(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CompradorPrincipal principal)) {
            return SesionCompradorResponse.anonima();
        }
        return new SesionCompradorResponse(true, principal.email(), principal.nombreCompleto());
    }

    /** Paso 1 del registro: envía un PIN de verificación al correo. */
    @PostMapping("/verificacion/solicitar")
    public ResponseEntity<Map<String, String>> solicitarPin(@Valid @RequestBody SolicitarPinRequest cuerpo) {
        verificacionService.solicitarPin(cuerpo.correo());
        return ResponseEntity.ok(Map.of("mensaje", "Te enviamos un código a tu correo."));
    }

    /** Paso 2 del registro: confirma el PIN recibido. */
    @PostMapping("/verificacion/confirmar")
    public ResponseEntity<Map<String, String>> confirmarPin(@Valid @RequestBody ConfirmarPinRequest cuerpo) {
        verificacionService.confirmarPin(cuerpo.correo(), cuerpo.pin());
        return ResponseEntity.ok(Map.of("mensaje", "Correo verificado. Completa tu registro."));
    }

    /** Paso 3 del registro: crea la cuenta (el correo debe estar verificado) e inicia sesión. */
    @PostMapping("/registro")
    public SesionCompradorResponse registro(@Valid @RequestBody RegistroCompradorRequest cuerpo,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        CompradorAutenticado comprador = autenticacionService.registrar(
                cuerpo.correo(), cuerpo.password(), cuerpo.nombre(), cuerpo.telefono(), cuerpo.carrera());
        return abrirSesion(comprador, request, response);
    }

    @PostMapping("/login")
    public SesionCompradorResponse login(@Valid @RequestBody LoginCompradorRequest cuerpo,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        CompradorAutenticado comprador = autenticacionService.autenticar(cuerpo.correo(), cuerpo.password());
        return abrirSesion(comprador, request, response);
    }

    // ---------- Recuperación de contraseña ----------

    /** Paso 1: envía un PIN al correo de una cuenta existente. */
    @PostMapping("/recuperacion/solicitar")
    public ResponseEntity<Map<String, String>> solicitarRecuperacion(@Valid @RequestBody SolicitarPinRequest cuerpo) {
        verificacionService.solicitarPinRecuperacion(cuerpo.correo());
        return ResponseEntity.ok(Map.of("mensaje", "Te enviamos un código a tu correo."));
    }

    /** Paso 2: confirma el PIN de recuperación. */
    @PostMapping("/recuperacion/confirmar")
    public ResponseEntity<Map<String, String>> confirmarRecuperacion(@Valid @RequestBody ConfirmarPinRequest cuerpo) {
        verificacionService.confirmarPin(cuerpo.correo(), cuerpo.pin());
        return ResponseEntity.ok(Map.of("mensaje", "Código verificado. Crea tu nueva contraseña."));
    }

    /** Paso 3: define la nueva contraseña (requiere PIN verificado). */
    @PostMapping("/recuperacion/restablecer")
    public ResponseEntity<Map<String, String>> restablecer(@Valid @RequestBody RestablecerPasswordRequest cuerpo) {
        autenticacionService.restablecerPassword(cuerpo.correo(), cuerpo.password());
        return ResponseEntity.ok(Map.of("mensaje", "Tu contraseña fue actualizada. Ya puedes iniciar sesión."));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request,
                                       HttpServletResponse response,
                                       Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    private SesionCompradorResponse abrirSesion(CompradorAutenticado comprador,
                                                HttpServletRequest request,
                                                HttpServletResponse response) {
        CompradorPrincipal principal = new CompradorPrincipal(
                comprador.compradorId(), comprador.email(), comprador.nombreCompleto());
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_COMPRADOR")));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return new SesionCompradorResponse(true, principal.email(), principal.nombreCompleto());
    }
}
