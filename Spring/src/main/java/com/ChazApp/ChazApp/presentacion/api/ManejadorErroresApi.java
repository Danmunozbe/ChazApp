package com.ChazApp.ChazApp.presentacion.api;

import com.ChazApp.ChazApp.negocio.excepcion.CredencialesInvalidasException;
import com.ChazApp.ChazApp.negocio.excepcion.CuentaBloqueadaException;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException.ProductoAgotado;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.negocio.excepcion.RegistroInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.VerificacionInvalidaException;
import com.ChazApp.ChazApp.negocio.servicio.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;

/** Traduce excepciones de negocio a respuestas JSON legibles. */
@RestControllerAdvice(basePackageClasses = ManejadorErroresApi.class)
public class ManejadorErroresApi {

    public record RespuestaError(
            String mensaje,
            List<ProductoAgotado> productosAgotados,
            Long segundosRestantes) {
        static RespuestaError de(String mensaje) {
            return new RespuestaError(mensaje, List.of(), null);
        }
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<RespuestaError> noEncontrado(RecursoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(RespuestaError.de(ex.getMessage()));
    }

    @ExceptionHandler(ProductosAgotadosException.class)
    public ResponseEntity<RespuestaError> agotados(ProductosAgotadosException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new RespuestaError(ex.getMessage(), ex.getProductosAgotados(), null));
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<RespuestaError> credenciales(CredencialesInvalidasException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(RespuestaError.de(ex.getMessage()));
    }

    @ExceptionHandler(CuentaBloqueadaException.class)
    public ResponseEntity<RespuestaError> bloqueada(CuentaBloqueadaException ex) {
        return ResponseEntity.status(HttpStatus.LOCKED)
                .body(new RespuestaError(ex.getMessage(), List.of(), ex.getSegundosRestantes()));
    }

    @ExceptionHandler(PedidoInvalidoException.class)
    public ResponseEntity<RespuestaError> invalido(PedidoInvalidoException ex) {
        return ResponseEntity.badRequest().body(RespuestaError.de(ex.getMessage()));
    }

    @ExceptionHandler({VerificacionInvalidaException.class, RegistroInvalidoException.class})
    public ResponseEntity<RespuestaError> registroComprador(RuntimeException ex) {
        return ResponseEntity.badRequest().body(RespuestaError.de(ex.getMessage()));
    }

    @ExceptionHandler(EmailService.EnvioCorreoException.class)
    public ResponseEntity<RespuestaError> envioCorreo(EmailService.EnvioCorreoException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(RespuestaError.de(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getAllErrors().stream()
                .map(e -> e.getDefaultMessage())
                .distinct()
                .reduce((a, b) -> a + " " + b)
                .orElse("Datos inválidos.");
        return ResponseEntity.badRequest().body(RespuestaError.de(mensaje));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<RespuestaError> imagenDemasiadoGrande(MaxUploadSizeExceededException ex) {
        return ResponseEntity.badRequest().body(RespuestaError.de("La imagen no puede superar 2 MB."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaError> cuerpoIlegible(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(RespuestaError.de("El cuerpo de la solicitud no es un JSON válido."));
    }
}
