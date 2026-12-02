package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.dto.VendedorAutenticado;
import com.ChazApp.ChazApp.negocio.servicio.AutenticacionVendedorService;
import com.ChazApp.ChazApp.presentacion.seguridad.VendedorPrincipal;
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
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AutenticacionApiController {

    private final AutenticacionVendedorService autenticacionService;
    private final SecurityContextRepository securityContextRepository;

    public AutenticacionApiController(AutenticacionVendedorService autenticacionService,
                                      SecurityContextRepository securityContextRepository) {
        this.autenticacionService = autenticacionService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @GetMapping("/sesion")
    public SesionVendedorResponse sesion(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof VendedorPrincipal principal)) {
            return SesionVendedorResponse.anonima();
        }
        return new SesionVendedorResponse(true, principal.chazaId(), principal.usuario(), principal.chazaNombre());
    }

    @PostMapping("/login")
    public SesionVendedorResponse login(@Valid @RequestBody LoginVendedorRequest cuerpo,
                                        HttpServletRequest request,
                                        HttpServletResponse response) {
        VendedorAutenticado vendedor = autenticacionService.autenticar(cuerpo.usuario(), cuerpo.password());
        VendedorPrincipal principal = new VendedorPrincipal(vendedor.vendedorId(), vendedor.chazaId(),
                vendedor.usuario(), vendedor.chazaNombre());
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_VENDEDOR")));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return new SesionVendedorResponse(true, principal.chazaId(), principal.usuario(), principal.chazaNombre());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request,
                                       HttpServletResponse response,
                                       Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }
}
