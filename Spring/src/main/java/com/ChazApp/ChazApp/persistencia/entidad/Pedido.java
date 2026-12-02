package com.ChazApp.ChazApp.persistencia.entidad;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pedido anticipado asociado a una chaza y a un código privado de seguimiento. */
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chaza_id", nullable = false)
    private Chaza chaza;

    @Column(name = "nombre_estudiante", nullable = false, length = 80)
    private String nombreEstudiante;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private EstadoPedido estado;

    /** Solo existe mientras el pedido está listo para recoger. */
    @Column(length = 4, unique = true)
    private String pin;

    @Column(name = "pin_generado_en")
    private LocalDateTime pinGeneradoEn;

    @Column(name = "fecha_entrega")
    private LocalDateTime fechaEntrega;

    /** Token no predecible usado por el comprador para consultar su pedido. */
    @Column(name = "token_seguimiento", length = 36, unique = true)
    private String tokenSeguimiento;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ItemPedido> items = new ArrayList<>();

    protected Pedido() {
        // Requerido por JPA
    }

    public Pedido(Chaza chaza, String nombreEstudiante, LocalDateTime fechaHora, String tokenSeguimiento) {
        this.chaza = chaza;
        this.nombreEstudiante = nombreEstudiante;
        this.fechaHora = fechaHora;
        this.tokenSeguimiento = tokenSeguimiento;
        this.estado = EstadoPedido.RECIBIDO;
    }

    public void agregarItem(Producto producto, int cantidad) {
        items.add(new ItemPedido(this, producto, cantidad, producto.getPrecio()));
    }

    public void iniciarPreparacion() {
        exigirEstado(EstadoPedido.RECIBIDO);
        estado = EstadoPedido.EN_PREPARACION;
    }

    public void marcarListo(String pin, LocalDateTime ahora) {
        exigirEstado(EstadoPedido.EN_PREPARACION);
        this.pin = pin;
        this.pinGeneradoEn = ahora;
        this.estado = EstadoPedido.LISTO;
    }

    public boolean pinCoincide(String pinIngresado) {
        return estado == EstadoPedido.LISTO && pin != null && pin.equals(pinIngresado);
    }

    public void entregar(String pinIngresado, LocalDateTime ahora) {
        exigirEstado(EstadoPedido.LISTO);
        if (!pinCoincide(pinIngresado)) {
            throw new IllegalArgumentException("El PIN no corresponde a un pedido listo de esta chaza.");
        }
        estado = EstadoPedido.ENTREGADO;
        fechaEntrega = ahora;
        pin = null; // Permite reutilizar el PIN en una sesión futura.
    }

    private void exigirEstado(EstadoPedido esperado) {
        if (estado != esperado) {
            throw new IllegalStateException("El pedido debe estar en estado " + esperado.getEtiqueta()
                    + ", pero está en " + estado.getEtiqueta() + ".");
        }
    }

    public int getTotal() { return items.stream().mapToInt(ItemPedido::getSubtotal).sum(); }
    public Long getId() { return id; }
    public Chaza getChaza() { return chaza; }
    public String getNombreEstudiante() { return nombreEstudiante; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public EstadoPedido getEstado() { return estado; }
    public String getPin() { return pin; }
    public LocalDateTime getPinGeneradoEn() { return pinGeneradoEn; }
    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public String getTokenSeguimiento() { return tokenSeguimiento; }
    public List<ItemPedido> getItems() { return Collections.unmodifiableList(items); }
}
