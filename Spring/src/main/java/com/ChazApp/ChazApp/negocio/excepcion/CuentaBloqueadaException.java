package com.ChazApp.ChazApp.negocio.excepcion;

public class CuentaBloqueadaException extends RuntimeException {
    private final long segundosRestantes;

    public CuentaBloqueadaException(long segundosRestantes) {
        super("Demasiados intentos. Intenta de nuevo en " + segundosRestantes + " segundos.");
        this.segundosRestantes = segundosRestantes;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
