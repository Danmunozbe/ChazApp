package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.VendedorAutenticado;
import com.ChazApp.ChazApp.negocio.excepcion.CredencialesInvalidasException;
import com.ChazApp.ChazApp.negocio.excepcion.CuentaBloqueadaException;
import com.ChazApp.ChazApp.persistencia.entidad.Vendedor;
import com.ChazApp.ChazApp.persistencia.repositorio.VendedorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Autentica vendedores y aplica el bloqueo temporal después de cinco fallos. */
@Service
public class AutenticacionVendedorService {

    private final VendedorRepository vendedorRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final int maxIntentos;
    private final long segundosBloqueo;

    public AutenticacionVendedorService(
            VendedorRepository vendedorRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${chazapp.seguridad.max-intentos:5}") int maxIntentos,
            @Value("${chazapp.seguridad.bloqueo-segundos:67}") long segundosBloqueo) {
        this.vendedorRepository = vendedorRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.maxIntentos = maxIntentos;
        this.segundosBloqueo = segundosBloqueo;
    }

    @Transactional(noRollbackFor = {CredencialesInvalidasException.class, CuentaBloqueadaException.class})
    public VendedorAutenticado autenticar(String usuario, String password) {
        Vendedor vendedor = vendedorRepository.findByUsuarioIgnoreCase(usuario.trim())
                .orElseThrow(CredencialesInvalidasException::new);
        LocalDateTime ahora = LocalDateTime.now(clock);

        if (vendedor.estaBloqueado(ahora)) {
            throw new CuentaBloqueadaException(vendedor.segundosRestantes(ahora));
        }

        if (!passwordEncoder.matches(password, vendedor.getPasswordHash())) {
            vendedor.registrarFallo(ahora, maxIntentos, segundosBloqueo);
            vendedorRepository.save(vendedor);
            if (vendedor.estaBloqueado(ahora)) {
                throw new CuentaBloqueadaException(vendedor.segundosRestantes(ahora));
            }
            throw new CredencialesInvalidasException();
        }

        vendedor.registrarExito();
        vendedorRepository.save(vendedor);
        return new VendedorAutenticado(vendedor.getId(), vendedor.getChaza().getId(),
                vendedor.getUsuario(), vendedor.getChaza().getNombre());
    }
}
