package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.excepcion.RegistroInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.VerificacionInvalidaException;
import com.ChazApp.ChazApp.persistencia.entidad.VerificacionCorreo;
import com.ChazApp.ChazApp.persistencia.repositorio.CompradorRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.VerificacionCorreoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Genera y valida el PIN de verificación de correo durante el registro del comprador.
 * El PIN se guarda hasheado, expira a los pocos minutos y tiene un máximo de intentos.
 */
@Service
public class VerificacionCorreoService {

    private static final int ESPACIO_PIN = 1_000_000; // PIN de 6 dígitos
    private static final int MAX_INTENTOS = 5;

    private final VerificacionCorreoRepository verificacionRepository;
    private final CompradorRepository compradorRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final long minutosVigencia;
    private final SecureRandom random = new SecureRandom();

    public VerificacionCorreoService(
            VerificacionCorreoRepository verificacionRepository,
            CompradorRepository compradorRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${chazapp.verificacion.minutos-vigencia:10}") long minutosVigencia) {
        this.verificacionRepository = verificacionRepository;
        this.compradorRepository = compradorRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.minutosVigencia = minutosVigencia;
    }

    /** Genera un PIN para registrar una cuenta nueva (el correo NO debe existir aún). */
    @Transactional
    public void solicitarPin(String emailBruto) {
        String email = normalizar(emailBruto);
        if (compradorRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistroInvalidoException("Ese correo ya tiene una cuenta. Inicia sesión.");
        }
        generarYEnviarPin(email, "Tu código de verificación para crear tu cuenta en ChazApp es: ");
    }

    /** Genera un PIN para recuperar la contraseña (el correo SÍ debe existir). */
    @Transactional
    public void solicitarPinRecuperacion(String emailBruto) {
        String email = normalizar(emailBruto);
        if (!compradorRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistroInvalidoException("No existe una cuenta con ese correo.");
        }
        generarYEnviarPin(email, "Tu código para restablecer tu contraseña en ChazApp es: ");
    }

    /** Genera un PIN, lo guarda hasheado y lo envía al correo indicado. */
    private void generarYEnviarPin(String email, String introduccion) {
        String pin = String.format("%06d", random.nextInt(ESPACIO_PIN));
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDateTime expira = ahora.plusMinutes(minutosVigencia);
        String pinHash = passwordEncoder.encode(pin);

        VerificacionCorreo verificacion = verificacionRepository.findByEmailIgnoreCase(email)
                .map(existente -> { existente.renovar(pinHash, expira, ahora); return existente; })
                .orElseGet(() -> new VerificacionCorreo(email, pinHash, expira, ahora));
        verificacionRepository.save(verificacion);

        emailService.enviar(email, "Tu código de verificación de ChazApp",
                "Hola,\n\n" + introduccion + pin
                        + "\n\nEste código vence en " + minutosVigencia + " minutos.\n"
                        + "Si no solicitaste este código, ignora este mensaje.\n\n— Equipo ChazApp");
    }

    /** Valida el PIN; si es correcto marca el correo como verificado. */
    @Transactional
    public void confirmarPin(String emailBruto, String pin) {
        String email = normalizar(emailBruto);
        VerificacionCorreo verificacion = verificacionRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new VerificacionInvalidaException(
                        "No hay un código pendiente para ese correo. Solicítalo de nuevo."));

        LocalDateTime ahora = LocalDateTime.now(clock);
        if (verificacion.estaExpirado(ahora)) {
            throw new VerificacionInvalidaException("El código expiró. Solicita uno nuevo.");
        }
        if (verificacion.getIntentos() >= MAX_INTENTOS) {
            throw new VerificacionInvalidaException("Demasiados intentos. Solicita un código nuevo.");
        }
        if (!passwordEncoder.matches(pin, verificacion.getPinHash())) {
            verificacion.registrarIntentoFallido();
            verificacionRepository.save(verificacion);
            throw new VerificacionInvalidaException("El código no es correcto.");
        }

        verificacion.marcarVerificado();
        verificacionRepository.save(verificacion);
    }

    /** Indica si el correo superó la verificación por PIN (uso interno del registro). */
    public boolean estaVerificado(String emailBruto) {
        String email = normalizar(emailBruto);
        return verificacionRepository.findByEmailIgnoreCase(email)
                .map(VerificacionCorreo::isVerificado)
                .orElse(false);
    }

    /** Elimina el registro de verificación una vez creada la cuenta. */
    @Transactional
    public void consumir(String emailBruto) {
        String email = normalizar(emailBruto);
        verificacionRepository.findByEmailIgnoreCase(email)
                .ifPresent(verificacionRepository::delete);
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
