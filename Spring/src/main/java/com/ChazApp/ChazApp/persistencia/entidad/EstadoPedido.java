package com.ChazApp.ChazApp.persistencia.entidad;

/**
 * Flujo de un pedido: RECIBIDO -> EN_PREPARACION -> LISTO -> ENTREGADO.
 * CU-03 exige que la transición final solo ocurra al validar el PIN.
 */
public enum EstadoPedido {
    RECIBIDO("Recibido"),
    EN_PREPARACION("En preparación"),
    LISTO("Listo para recoger"),
    ENTREGADO("Entregado");

    private final String etiqueta;

    EstadoPedido(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esPendientePreparacion() {
        return this == RECIBIDO || this == EN_PREPARACION;
    }

    public EstadoPedido siguiente() {
        return switch (this) {
            case RECIBIDO -> EN_PREPARACION;
            case EN_PREPARACION -> LISTO;
            case LISTO -> ENTREGADO;
            case ENTREGADO -> null;
        };
    }

    public boolean puedeAvanzarA(EstadoPedido destino) {
        return destino == siguiente();
    }
}
