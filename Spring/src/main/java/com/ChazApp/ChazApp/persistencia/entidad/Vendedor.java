package com.ChazApp.ChazApp.persistencia.entidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

/** Cuenta de acceso del vendedor ligada a una sola chaza. */
@Entity
@Table(name = "vendedores")
public class Vendedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chaza_id", nullable = false, unique = true)
    private Chaza chaza;

    @Column(nullable = false, unique = true, length = 80)
    private String usuario;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Version
    private Long version;

    protected Vendedor() {
        // Requerido por JPA
    }

    public Vendedor(Chaza chaza, String usuario, String passwordHash) {
        this.chaza = chaza;
        this.usuario = usuario;
        this.passwordHash = passwordHash;
    }

    public boolean estaBloqueado(LocalDateTime ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    public long segundosRestantes(LocalDateTime ahora) {
        if (!estaBloqueado(ahora)) return 0;
        return Math.max(1, java.time.Duration.between(ahora, bloqueadoHasta).toSeconds());
    }

    public void registrarFallo(LocalDateTime ahora, int maxIntentos, long segundosBloqueo) {
        if (bloqueadoHasta != null && !bloqueadoHasta.isAfter(ahora)) {
            intentosFallidos = 0;
            bloqueadoHasta = null;
        }
        intentosFallidos++;
        if (intentosFallidos >= maxIntentos) {
            bloqueadoHasta = ahora.plusSeconds(segundosBloqueo);
        }
    }

    public void registrarExito() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    public Long getId() { return id; }
    public Chaza getChaza() { return chaza; }
    public String getUsuario() { return usuario; }
    public String getPasswordHash() { return passwordHash; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public LocalDateTime getBloqueadoHasta() { return bloqueadoHasta; }
}
