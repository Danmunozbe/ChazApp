package com.ChazApp.ChazApp.negocio.servicio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envío de correos. Funciona en dos modos:
 * <ul>
 *   <li><b>Real</b>: si {@code chazapp.correo.habilitado=true} y hay credenciales SMTP,
 *       el correo sale de verdad a través de {@link JavaMailSender}.</li>
 *   <li><b>Registro (log)</b>: en cualquier otro caso el contenido se escribe en el log,
 *       de modo que el proyecto funciona en localhost sin configurar nada.</li>
 * </ul>
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final boolean habilitado;
    private final String remitente;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${chazapp.correo.habilitado:false}") boolean habilitado,
            @Value("${chazapp.correo.remitente:no-reply@chazapp.local}") String remitente) {
        this.mailSender = mailSender;
        this.habilitado = habilitado;
        this.remitente = remitente;
    }

    public void enviar(String destinatario, String asunto, String cuerpo) {
        if (!habilitado) {
            log.info("""
                    [CORREO SIMULADO - envío deshabilitado]
                    Para: {}
                    Asunto: {}
                    ------
                    {}
                    ------""", destinatario, asunto, cuerpo);
            return;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destinatario);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            mailSender.send(mensaje);
            log.info("Correo enviado a {} (asunto: {})", destinatario, asunto);
        } catch (Exception e) {
            // No reventamos el flujo del usuario por un fallo de correo; se registra y se deja rastro.
            log.error("No se pudo enviar el correo a {}: {}", destinatario, e.getMessage());
            throw new EnvioCorreoException("No se pudo enviar el correo de verificación. Intenta de nuevo.");
        }
    }

    /** Fallo técnico al enviar el correo. */
    public static class EnvioCorreoException extends RuntimeException {
        public EnvioCorreoException(String mensaje) {
            super(mensaje);
        }
    }
}
