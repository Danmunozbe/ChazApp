package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.CompradorAutenticado;
import com.ChazApp.ChazApp.negocio.excepcion.CredencialesInvalidasException;
import com.ChazApp.ChazApp.negocio.excepcion.RegistroInvalidoException;
import com.ChazApp.ChazApp.persistencia.entidad.Comprador;
import com.ChazApp.ChazApp.persistencia.repositorio.CompradorRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Registro e inicio de sesión del comprador. La contraseña se guarda hasheada con BCrypt. */
@Service
public class AutenticacionCompradorService {

    private final CompradorRepository compradorRepository;
    private final VerificacionCorreoService verificacionService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AutenticacionCompradorService(
            CompradorRepository compradorRepository,
            VerificacionCorreoService verificacionService,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.compradorRepository = compradorRepository;
        this.verificacionService = verificacionService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Crea la cuenta del comprador. Exige que el correo haya sido verificado por PIN
     * y que no exista ya una cuenta con ese correo.
     */
    @Transactional
    public CompradorAutenticado registrar(String emailBruto, String password, String nombreCompleto,
                                          String telefono, String carrera) {
        String email = normalizar(emailBruto);
        if (compradorRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistroInvalidoException("Ese correo ya tiene una cuenta. Inicia sesión.");
        }
        if (!verificacionService.estaVerificado(email)) {
            throw new RegistroInvalidoException("Primero verifica tu correo con el código que te enviamos.");
        }

        Comprador comprador = new Comprador(
                email,
                passwordEncoder.encode(password),
                nombreCompleto.trim(),
                telefono == null ? null : telefono.trim(),
                carrera == null ? null : carrera.trim(),
                LocalDateTime.now(clock));
        compradorRepository.save(comprador);
        verificacionService.consumir(email);

        return new CompradorAutenticado(comprador.getId(), comprador.getEmail(), comprador.getNombreCompleto());
    }

    /**
     * Cambia la contraseña del comprador. Exige que el correo haya sido verificado por PIN
     * (vía el flujo de recuperación) y que la cuenta exista.
     */
    @Transactional
    public void restablecerPassword(String emailBruto, String nuevaPassword) {
        String email = normalizar(emailBruto);
        if (!verificacionService.estaVerificado(email)) {
            throw new RegistroInvalidoException("Primero verifica tu correo con el código que te enviamos.");
        }
        Comprador comprador = compradorRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RegistroInvalidoException("No existe una cuenta con ese correo."));
        comprador.cambiarPassword(passwordEncoder.encode(nuevaPassword));
        compradorRepository.save(comprador);
        verificacionService.consumir(email);
    }

    @Transactional(readOnly = true)
    public CompradorAutenticado autenticar(String emailBruto, String password) {
        String email = normalizar(emailBruto);
        Comprador comprador = compradorRepository.findByEmailIgnoreCase(email)
                .orElseThrow(CredencialesInvalidasException::new);
        if (!passwordEncoder.matches(password, comprador.getPasswordHash())) {
            throw new CredencialesInvalidasException();
        }
        return new CompradorAutenticado(comprador.getId(), comprador.getEmail(), comprador.getNombreCompleto());
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
