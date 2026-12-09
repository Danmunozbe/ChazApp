package com.ChazApp.ChazApp.negocio.excepcion;

/** El PIN de verificación es incorrecto, expiró o no se solicitó. */
public class VerificacionInvalidaException extends RuntimeException {
    public VerificacionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
