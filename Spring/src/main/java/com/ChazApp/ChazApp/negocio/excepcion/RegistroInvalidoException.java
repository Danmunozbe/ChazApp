package com.ChazApp.ChazApp.negocio.excepcion;

/** Datos de registro del comprador inválidos (p. ej. correo ya registrado o no verificado). */
public class RegistroInvalidoException extends RuntimeException {
    public RegistroInvalidoException(String mensaje) {
        super(mensaje);
    }
}
